package com.afterschool.service;

import com.afterschool.common.BizException;
import com.afterschool.common.UserContext;
import com.afterschool.entity.Student;
import com.afterschool.entity.Subsidy;
import com.afterschool.mapper.SubsidyMapper;
import com.afterschool.mapper.StatsMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 减免资格：家长上传证明提交申请，教务处审核，通过后按比例抵扣缴费。
 */
@Service
public class SubsidyService {

    private final SubsidyMapper subsidyMapper;
    private final StatsMapper statsMapper;
    private final EnrollService enrollService;
    private final Lookup lookup;

    public SubsidyService(SubsidyMapper subsidyMapper, StatsMapper statsMapper,
                          EnrollService enrollService, Lookup lookup) {
        this.subsidyMapper = subsidyMapper;
        this.statsMapper = statsMapper;
        this.enrollService = enrollService;
        this.lookup = lookup;
    }

    public Page<Subsidy> page(Integer page, Integer size, Integer status, String type,
                              String term, String keyword) {
        List<Long> studentIds = null;
        if (keyword != null && !keyword.isBlank()) {
            studentIds = queryStudentsByName(keyword);
            if (studentIds.isEmpty()) {
                return new Page<>(1, 10);
            }
        }
        Page<Subsidy> p = subsidyMapper.selectPage(Pages.of(page, size),
                Wrappers.<Subsidy>lambdaQuery()
                        .eq(status != null, Subsidy::getAuditStatus, status)
                        .eq(type != null && !type.isBlank(), Subsidy::getSubsidyType, type)
                        .eq(term != null && !term.isBlank(), Subsidy::getValidTerm, term)
                        .in(studentIds != null, Subsidy::getStudentId, studentIds)
                        .orderByDesc(Subsidy::getCreateTime));
        fill(p.getRecords());
        return p;
    }

    public List<Subsidy> listByStudent(Long studentId) {
        enrollService.assertStudentMine(studentId);
        List<Subsidy> list = subsidyMapper.selectList(Wrappers.<Subsidy>lambdaQuery()
                .eq(Subsidy::getStudentId, studentId).orderByDesc(Subsidy::getCreateTime));
        fill(list);
        return list;
    }

    public void fill(List<Subsidy> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Map<Long, Student> students = lookup.students(list.stream().map(Subsidy::getStudentId)
                .collect(Collectors.toList()));
        Map<Long, String> parents = lookup.userNames(students.values().stream()
                .map(Student::getParentId).collect(Collectors.toList()));
        for (Subsidy s : list) {
            Student st = students.get(s.getStudentId());
            if (st != null) {
                s.setStudentName(st.getName());
                s.setGrade(st.getGrade());
                s.setClassName(st.getClassName());
                s.setParentName(parents.get(st.getParentId()));
            }
            BigDecimal amount = statsMapper.studentAmount(s.getStudentId());
            s.setAmountInvolved(amount == null ? BigDecimal.ZERO : amount);
        }
    }

    @Transactional
    public Subsidy apply(Long studentId, String type, BigDecimal ratio, String proofFile, String term) {
        if (studentId == null) {
            throw new BizException(400, "请选择学生");
        }
        enrollService.assertStudentMine(studentId);
        if (type == null || type.isBlank()) {
            throw new BizException(400, "请选择减免类型");
        }
        if (proofFile == null || proofFile.isBlank()) {
            throw new BizException(400, "请上传证明材料");
        }
        if (ratio == null || ratio.compareTo(BigDecimal.ZERO) <= 0
                || ratio.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BizException(400, "减免比例应在 0-100 之间");
        }
        String validTerm = (term == null || term.isBlank()) ? CourseService.CURRENT_TERM_LABEL : term;
        Long dup = subsidyMapper.selectCount(Wrappers.<Subsidy>lambdaQuery()
                .eq(Subsidy::getStudentId, studentId)
                .eq(Subsidy::getValidTerm, validTerm)
                .in(Subsidy::getAuditStatus, 0, 1));
        if (dup != null && dup > 0) {
            throw new BizException(400, "该学生本学期已有减免申请，请勿重复提交");
        }
        Subsidy s = new Subsidy();
        s.setSubsidyNo("JM" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")));
        s.setStudentId(studentId);
        s.setSubsidyType(type);
        s.setRatio(ratio);
        s.setProofFile(proofFile);
        s.setAuditStatus(0);
        s.setValidTerm(validTerm);
        s.setCreateTime(LocalDateTime.now());
        subsidyMapper.insert(s);
        return s;
    }

    @Transactional
    public void audit(Long id, boolean pass, String remark) {
        Subsidy db = subsidyMapper.selectById(id);
        if (db == null) {
            throw new BizException(404, "减免申请不存在");
        }
        if (db.getAuditStatus() != null && db.getAuditStatus() != 0) {
            throw new BizException(400, "该申请已审核过");
        }
        Subsidy upd = new Subsidy();
        upd.setId(id);
        upd.setAuditStatus(pass ? 1 : 2);
        upd.setAuditBy(UserContext.userId());
        upd.setAuditTime(LocalDateTime.now());
        upd.setAuditRemark(remark == null || remark.isBlank()
                ? (pass ? "材料齐全，按政策减免" : "证明材料不符合要求") : remark);
        subsidyMapper.updateById(upd);
    }

    private List<Long> queryStudentsByName(String keyword) {
        return lookup.students(subsidyMapper.selectList(null).stream()
                        .map(Subsidy::getStudentId).collect(Collectors.toList()))
                .values().stream()
                .filter(s -> s.getName() != null && s.getName().contains(keyword))
                .map(Student::getId).distinct().collect(Collectors.toList());
    }
}
