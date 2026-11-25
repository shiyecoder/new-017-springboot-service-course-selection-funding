package com.afterschool.service;

import com.afterschool.common.BizException;
import com.afterschool.entity.AfterClassCourse;
import com.afterschool.entity.LessonSession;
import com.afterschool.entity.Settlement;
import com.afterschool.entity.Student;
import com.afterschool.mapper.AfterClassCourseMapper;
import com.afterschool.mapper.LessonSessionMapper;
import com.afterschool.mapper.SettlementMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 经费结算：按「已确认课时 × 课时单价」汇总到教师。
 * 生成逻辑幂等：同一学期同一课程重复生成只更新课时与金额，不会重复插入。
 */
@Service
public class SettlementService {

    private final SettlementMapper settlementMapper;
    private final AfterClassCourseMapper courseMapper;
    private final LessonSessionMapper sessionMapper;
    private final Lookup lookup;

    public SettlementService(SettlementMapper settlementMapper, AfterClassCourseMapper courseMapper,
                             LessonSessionMapper sessionMapper, Lookup lookup) {
        this.settlementMapper = settlementMapper;
        this.courseMapper = courseMapper;
        this.sessionMapper = sessionMapper;
        this.lookup = lookup;
    }

    public Page<Settlement> page(Integer page, Integer size, String term, Long teacherId, Integer status) {
        Page<Settlement> p = settlementMapper.selectPage(Pages.of(page, size),
                Wrappers.<Settlement>lambdaQuery()
                        .eq(term != null && !term.isBlank(), Settlement::getTerm, term)
                        .eq(teacherId != null, Settlement::getTeacherId, teacherId)
                        .eq(status != null, Settlement::getStatus, status)
                        .orderByAsc(Settlement::getTeacherId).orderByAsc(Settlement::getCourseId));
        fill(p.getRecords());
        return p;
    }

    public List<Settlement> listByTeacher(Long teacherId, String term) {
        List<Settlement> list = settlementMapper.selectList(Wrappers.<Settlement>lambdaQuery()
                .eq(Settlement::getTeacherId, teacherId)
                .eq(term != null && !term.isBlank(), Settlement::getTerm, term)
                .orderByDesc(Settlement::getCreateTime));
        fill(list);
        return list;
    }

    public void fill(List<Settlement> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Map<Long, String> teachers = lookup.userNames(list.stream().map(Settlement::getTeacherId)
                .collect(Collectors.toList()));
        Map<Long, AfterClassCourse> courses = lookup.courses(list.stream().map(Settlement::getCourseId)
                .collect(Collectors.toList()));
        for (Settlement s : list) {
            s.setTeacherName(teachers.get(s.getTeacherId()));
            AfterClassCourse c = courses.get(s.getCourseId());
            if (c != null) {
                s.setCourseName(c.getName());
                s.setCategory(c.getCategory());
            }
        }
    }

    /**
     * 生成本学期结算表：逐课程统计教师已确认课时。
     * 未确认的课时不计入，这是教师端「确认课时」这一步的意义。
     */
    @Transactional
    public Map<String, Object> generate(String term) {
        String target = (term == null || term.isBlank()) ? CourseService.CURRENT_TERM_LABEL : term;
        String dbTerm = target.contains("春季") ? CourseService.CURRENT_TERM : "2025秋";
        List<AfterClassCourse> courses = courseMapper.selectList(Wrappers.<AfterClassCourse>lambdaQuery()
                .eq(AfterClassCourse::getTerm, dbTerm)
                .in(AfterClassCourse::getStatus, 1, 2, 3));
        int created = 0;
        int updated = 0;
        BigDecimal total = BigDecimal.ZERO;
        int seq = settlementMapper.selectCount(null).intValue() + 1;
        for (AfterClassCourse c : courses) {
            Long confirmed = sessionMapper.selectCount(Wrappers.<LessonSession>lambdaQuery()
                    .eq(LessonSession::getCourseId, c.getId())
                    .eq(LessonSession::getConfirmed, 1));
            if (confirmed == null || confirmed == 0) {
                continue;
            }
            BigDecimal amount = c.getFeePerLesson().multiply(BigDecimal.valueOf(confirmed));
            Settlement exist = settlementMapper.selectOne(Wrappers.<Settlement>lambdaQuery()
                    .eq(Settlement::getTerm, target)
                    .eq(Settlement::getCourseId, c.getId()).last("limit 1"));
            if (exist == null) {
                Settlement s = new Settlement();
                s.setSettleNo(String.format("JS%s%03d", dbTerm, seq++));
                s.setTerm(target);
                s.setTeacherId(c.getTeacherId());
                s.setCourseId(c.getId());
                s.setActualLessons(confirmed.intValue());
                s.setUnitFee(c.getFeePerLesson());
                s.setTotalAmount(amount);
                s.setStatus(0);
                s.setCreateTime(LocalDateTime.now());
                settlementMapper.insert(s);
                created++;
            } else if (exist.getStatus() == null || exist.getStatus() == 0) {
                Settlement s = new Settlement();
                s.setId(exist.getId());
                s.setActualLessons(confirmed.intValue());
                s.setUnitFee(c.getFeePerLesson());
                s.setTotalAmount(amount);
                settlementMapper.updateById(s);
                updated++;
            }
            total = total.add(amount);
        }
        Map<String, Object> data = new java.util.HashMap<>();
        data.put("term", target);
        data.put("created", created);
        data.put("updated", updated);
        data.put("amount", total);
        return data;
    }

    /** 标记已发放 */
    @Transactional
    public void issue(Long id) {
        Settlement db = settlementMapper.selectById(id);
        if (db == null) {
            throw new BizException(404, "结算记录不存在");
        }
        if (db.getStatus() != null && db.getStatus() == 1) {
            throw new BizException(400, "该笔结算已发放");
        }
        Settlement upd = new Settlement();
        upd.setId(id);
        upd.setStatus(1);
        settlementMapper.updateById(upd);
    }

    /** 导出 Excel：给财务对账用，字段与页面表格一致 */
    public byte[] export(String term) throws IOException {
        String target = (term == null || term.isBlank()) ? CourseService.CURRENT_TERM_LABEL : term;
        List<Settlement> list = settlementMapper.selectList(Wrappers.<Settlement>lambdaQuery()
                .eq(Settlement::getTerm, target)
                .orderByAsc(Settlement::getTeacherId));
        fill(list);
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("经费结算表");
            CellStyle head = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            head.setFont(font);

            Row title = sheet.createRow(0);
            title.createCell(0).setCellValue(target + " 课后服务经费结算表");
            Row h = sheet.createRow(1);
            String[] cols = {"序号", "教师", "课程", "类别", "实际课时", "课时单价", "结算金额", "状态"};
            for (int i = 0; i < cols.length; i++) {
                h.createCell(i).setCellValue(cols[i]);
                h.getCell(i).setCellStyle(head);
            }
            int r = 2;
            BigDecimal sum = BigDecimal.ZERO;
            for (Settlement s : list) {
                Row row = sheet.createRow(r);
                row.createCell(0).setCellValue(r - 1);
                row.createCell(1).setCellValue(nvl(s.getTeacherName()));
                row.createCell(2).setCellValue(nvl(s.getCourseName()));
                row.createCell(3).setCellValue(nvl(s.getCategory()));
                row.createCell(4).setCellValue(s.getActualLessons() == null ? 0 : s.getActualLessons());
                row.createCell(5).setCellValue(s.getUnitFee() == null ? 0 : s.getUnitFee().doubleValue());
                row.createCell(6).setCellValue(s.getTotalAmount() == null ? 0 : s.getTotalAmount().doubleValue());
                row.createCell(7).setCellValue(s.getStatus() != null && s.getStatus() == 1 ? "已发放" : "待确认");
                sum = sum.add(s.getTotalAmount() == null ? BigDecimal.ZERO : s.getTotalAmount());
                r++;
            }
            Row foot = sheet.createRow(r);
            foot.createCell(0).setCellValue("合计");
            foot.createCell(6).setCellValue(sum.doubleValue());
            for (int i = 0; i < cols.length; i++) {
                sheet.setColumnWidth(i, 16 * 256);
            }
            wb.write(out);
            return out.toByteArray();
        }
    }

    private String nvl(String s) {
        return s == null ? "" : s;
    }
}
