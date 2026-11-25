package com.afterschool.service;

import com.afterschool.common.BizException;
import com.afterschool.common.UserContext;
import com.afterschool.entity.SysNotice;
import com.afterschool.mapper.SysNoticeMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 公告：管理端可增删改与上下线，家长/教师端只看到已发布且面向自己角色的。
 */
@Service
public class NoticeService {

    private final SysNoticeMapper noticeMapper;
    private final Lookup lookup;

    public NoticeService(SysNoticeMapper noticeMapper, Lookup lookup) {
        this.noticeMapper = noticeMapper;
        this.lookup = lookup;
    }

    /** 管理端分页：可按状态与关键词筛 */
    public Page<SysNotice> page(Integer page, Integer size, String keyword, Integer status) {
        Page<SysNotice> p = noticeMapper.selectPage(Pages.of(page, size), Wrappers.<SysNotice>lambdaQuery()
                .like(keyword != null && !keyword.isBlank(), SysNotice::getTitle, keyword)
                .eq(status != null, SysNotice::getPublishStatus, status)
                .orderByDesc(SysNotice::getCreateTime));
        fill(p.getRecords());
        return p;
    }

    /** 各端可见公告：已发布 + 面向本人角色或全体 */
    public List<SysNotice> visible(String role) {
        return noticeMapper.selectList(Wrappers.<SysNotice>lambdaQuery()
                .eq(SysNotice::getPublishStatus, 1)
                .and(w -> w.isNull(SysNotice::getTargetRole)
                        .or().eq(SysNotice::getTargetRole, "")
                        .or().eq(SysNotice::getTargetRole, role))
                .orderByDesc(SysNotice::getPublishAt).last("limit 20"));
    }

    public void fill(List<SysNotice> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Map<Long, String> names = lookup.userNames(list.stream().map(SysNotice::getCreateBy)
                .collect(java.util.stream.Collectors.toList()));
        list.forEach(n -> n.setCreateByName(names.get(n.getCreateBy())));
    }

    public SysNotice get(Long id) {
        SysNotice n = noticeMapper.selectById(id);
        if (n == null) {
            throw new BizException(404, "公告不存在");
        }
        return n;
    }

    @Transactional
    public SysNotice save(SysNotice body) {
        if (body.getTitle() == null || body.getTitle().isBlank()) {
            throw new BizException(400, "标题不能为空");
        }
        if (body.getContent() == null || body.getContent().isBlank()) {
            throw new BizException(400, "正文不能为空");
        }
        if (body.getId() == null) {
            body.setCreateBy(UserContext.userId());
            body.setCreateTime(LocalDateTime.now());
            if (body.getPublishStatus() == null) {
                body.setPublishStatus(0);
            }
            if (body.getPublishStatus() == 1 && body.getPublishAt() == null) {
                body.setPublishAt(LocalDateTime.now());
            }
            noticeMapper.insert(body);
        } else {
            SysNotice db = get(body.getId());
            body.setCreateBy(db.getCreateBy());
            body.setCreateTime(db.getCreateTime());
            if (body.getPublishStatus() != null && body.getPublishStatus() == 1 && body.getPublishAt() == null) {
                body.setPublishAt(LocalDateTime.now());
            }
            noticeMapper.updateById(body);
        }
        return get(body.getId());
    }

    @Transactional
    public void changeStatus(Long id, Integer status) {
        SysNotice db = get(id);
        SysNotice upd = new SysNotice();
        upd.setId(id);
        upd.setPublishStatus(status);
        if (status == 1 && db.getPublishAt() == null) {
            upd.setPublishAt(LocalDateTime.now());
        }
        noticeMapper.updateById(upd);
    }

    @Transactional
    public void delete(Long id) {
        get(id);
        noticeMapper.deleteById(id);
    }
}
