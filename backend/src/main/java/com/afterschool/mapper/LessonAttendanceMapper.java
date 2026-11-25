package com.afterschool.mapper;

import com.afterschool.entity.LessonAttendance;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * LessonAttendance 数据访问。单表 CRUD 由 MyBatis-Plus 生成，复杂查询见 StatsMapper。
 */
@Mapper
public interface LessonAttendanceMapper extends BaseMapper<LessonAttendance> {
}
