# 基于SpringBoot+Vue的中小学课后服务选课与经费管理系统

**项目编号** `NEW-017`  
**技术栈** Spring Boot / Vue / MySQL

需要源码、SQL 或配套资料，请通过[领取说明](https://github.com/shiyecoder/project-showcase/blob/main/GET-PROJECT.md)里的微信或抖音联系，发送「领取项目 NEW-017，基于SpringBoot+Vue的中小学课后服务选课与经费管理系统」。具体材料以回复为准。

## 项目简介

提供课程发布、学生选课、名额控制、课时统计与经费结算，支持减免政策与家长线上缴费，学期末自动生成课时费结算表。

「双减」后学校要开几十门课后服务课，选课靠发问卷、统计靠 Excel。课时费怎么算、外聘教师怎么结算、贫困生减免如何落实，每学期都要返工。

#### 适用角色

- **家长**　选课、缴费、查看课表与减免资格。
- **任课教师**　课程介绍、点名、课时确认。
- **教务管理员**　课程审核、名额配置、经费结算、减免审核。

#### 核心功能

**课程与选课**

- **课程浏览**　按年级、类别筛选，显示名额余量。
- **冲突校验**　同一时段只能选一门。
- **候补**　满员后可排队，有人退课自动补位。

**上课与考勤**

- **教师点名**　按名单勾选，缺席记录。
- **课时确认**　每次课需教师确认才计入结算。
- **课表查看**　家长可见孩子本周安排。

**经费与减免**

- **在线缴费**　按选课门数生成账单。
- **减免申请**　上传证明，教务审核。
- **结算表**　按教师汇总课时与金额，导出 Excel。

#### 业务流程与规则

**核心业务流程**

学校发布课后服务课程（校内教师或外聘机构）。家长按学生选课，系统校验时间冲突与名额。选课结束后生成课表，家长在线缴费。每次上课教师点名，课时自动累计。学期末按实际上课课时结算教师课时费。减免资格审核通过的学生按政策退费。

**关键业务规则**

未缴费的选课在选课截止后自动释放名额。减免审核通过后按比例退费，已支付部分原路退回。

#### 系统设计

- **分层约定**　Controller 只做参数校验与协议转换，业务规则全部落在 Service，Mapper 只负责数据访问。跨表事务在 Service 层用 @Transactional 声明，禁止在 Controller 中开启事务。

#### 业务数据

- **课后服务课程**　相关记录包括课程名、类别、任课教师、适用年级、名额、总课时、每课时费用。
- **选课记录**　相关记录包括课程、学生、行政班、未付、已付、已减免、已退、应缴金额、选课时间。
- **上课记录**　相关记录包括课程、上课日期、第几次、实到人数、教师是否确认。
- **减免资格**　相关记录包括学生、减免类型、减免比例、证明材料、待审、通过、驳回、有效学期。
- **经费结算**　相关记录包括学期、教师、课程、实际课时、课时单价、结算金额、待确认、已发放。

#### 技术栈与数据关联

案例采用 Spring Boot、MyBatis-Plus、Vue 3、Element Plus 和 MySQL。前端按角色提供操作页面、详情和查询入口，后端集中处理数据校验和业务状态，数据库保存流程各阶段产生的记录。阅读项目时可以先用课后服务课程、选课记录、上课记录定位核心数据，再对照页面操作前后的记录变化。查看业务页面时，可以把当前状态、提交人和处理结果放在一起核对。同一条记录从办理页面进入汇总查询之后，可以继续按对应业务条件回查详情，便于解释统计结果来自哪些操作。

## 界面截图

[![项目界面 1](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/01.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/01.jpg)
[![项目界面 2](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/02.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/02.jpg)

[![项目界面 3](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/03.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/03.jpg)
[![项目界面 4](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/04.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/04.jpg)

[![项目界面 5](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/05.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/05.jpg)
[![项目界面 6](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/06.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/06.jpg)

[![项目界面 7](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/07.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/07.jpg)
[![项目界面 8](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/08.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/08.jpg)

[![项目界面 9](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/09.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/09.jpg)
[![项目界面 10](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/10.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-017/10.jpg)

### 功能要点

- 课程与选课

- 上课与考勤

- 经费与减免

### 演示视频

原项目包含演示视频。联系时发送「领取项目 NEW-017」，可一并询问对应视频。

[返回项目总目录](https://github.com/shiyecoder/project-showcase)
