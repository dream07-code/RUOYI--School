package com.ruoyi.credit.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.domain.dto.ClassRequest;
import com.ruoyi.credit.domain.entity.College;
import com.ruoyi.credit.domain.entity.SchoolClass;
import com.ruoyi.credit.domain.entity.Student;
import com.ruoyi.credit.domain.entity.Teacher;
import com.ruoyi.credit.domain.entity.User;
import com.ruoyi.credit.domain.vo.ClassVO;
import com.ruoyi.credit.mapper.CollegeMapper;
import com.ruoyi.credit.mapper.SchoolClassMapper;
import com.ruoyi.credit.mapper.StudentMapper;
import com.ruoyi.credit.mapper.TeacherMapper;
import com.ruoyi.credit.mapper.UserMapper;
import com.ruoyi.credit.service.ClassService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ClassServiceImpl implements ClassService {

    private final SchoolClassMapper classMapper;
    private final CollegeMapper collegeMapper;
    private final TeacherMapper teacherMapper;
    private final UserMapper userMapper;
    private final StudentMapper studentMapper;

    public ClassServiceImpl(SchoolClassMapper classMapper,
                            CollegeMapper collegeMapper,
                            TeacherMapper teacherMapper,
                            UserMapper userMapper,
                            StudentMapper studentMapper) {
        this.classMapper = classMapper;
        this.collegeMapper = collegeMapper;
        this.teacherMapper = teacherMapper;
        this.userMapper = userMapper;
        this.studentMapper = studentMapper;
    }

    /**
     * 获取班级列表
     * @param collegeId
     * @param grade
     * @return
     */
    @Override
    public List<ClassVO> list(Long collegeId, String grade) {
        List<SchoolClass> classes = classMapper.selectList(Wrappers.<SchoolClass>lambdaQuery()
                .eq(collegeId != null, SchoolClass::getCollegeId, collegeId)
                .eq(grade != null && !grade.isBlank(), SchoolClass::getGrade, grade)
                .orderByAsc(SchoolClass::getCollegeId)
                .orderByAsc(SchoolClass::getGrade)
                .orderByAsc(SchoolClass::getId));
        return toVOs(classes);
    }

    /**
     * 转换为 VO，附带学院名、班主任名、学生数
     * @param classes
     * @return
     */
    private List<ClassVO> toVOs(List<SchoolClass> classes) {
        if (classes.isEmpty()) {
            return List.of();
        }
        Map<Long, String> collegeNames = namesById(collegeMapper.selectBatchIds(
                classes.stream().map(SchoolClass::getCollegeId).collect(Collectors.toSet())),
                College::getId, College::getName);
        Map<Long, String> teacherNames = teacherNames(
                classes.stream().map(SchoolClass::getTeacherId).filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, Long> studentCounts = studentCountByClass(
                classes.stream().map(SchoolClass::getId).collect(Collectors.toSet()));

        return classes.stream()
                .map(c -> ClassVO.of(c,
                        collegeNames.get(c.getCollegeId()),
                        c.getTeacherId() == null ? null : teacherNames.get(c.getTeacherId()),
                        studentCounts.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    /**
     * 创建班级
     * @param request
     * @return
     */
    @Override
    @Transactional
    public ClassVO create(ClassRequest request) {
        requireCollege(request.getCollegeId());
        requireTeacher(request.getTeacherId());
        SchoolClass entity = new SchoolClass();
        entity.setCollegeId(request.getCollegeId());
        entity.setName(request.getName().trim());
        entity.setGrade(request.getGrade().trim());
        entity.setTeacherId(request.getTeacherId());
        classMapper.insert(entity);
        return toVOs(List.of(entity)).get(0);
    }

    /**
     * 更新班级
     * @param id
     * @param request
     * @return
     */
    @Override
    @Transactional
    public ClassVO update(Long id, ClassRequest request) {
        require(id);
        requireCollege(request.getCollegeId());
        requireTeacher(request.getTeacherId());
        // teacher_id 可解绑，用 update wrapper 显式 set 以支持置空
        classMapper.update(null, Wrappers.<SchoolClass>lambdaUpdate()
                .eq(SchoolClass::getId, id)
                .set(SchoolClass::getCollegeId, request.getCollegeId())
                .set(SchoolClass::getName, request.getName().trim())
                .set(SchoolClass::getGrade, request.getGrade().trim())
                .set(SchoolClass::getTeacherId, request.getTeacherId()));
        return toVOs(List.of(require(id))).get(0);
    }

    /**
     * 删除班级，若班级下存在学生则拒绝删除
     * @param id
     */
    @Override
    @Transactional
    public void delete(Long id) {
        // 检查班级是否存在
        require(id);
        // 检查班级下是否存在学生
        long studentCount = studentMapper.selectCount(Wrappers.<Student>lambdaQuery().eq(Student::getClassId, id));
        if (studentCount > 0) {
            throw new BizException(ErrorCode.REFERENCE_EXISTS, "该班级下存在 " + studentCount + " 名学生，请先处理学生数据");
        }
        classMapper.deleteById(id);
    }

    /**
     * 检查班级是否存在，若不存在则抛出异常
     * @param id
     * @return
     */
    private SchoolClass require(Long id) {
        SchoolClass entity = classMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "班级不存在");
        }
        return entity;
    }

    /**
     * 检查学院是否存在，若不存在则抛出异常
     * @param collegeId
     */
    private void requireCollege(Long collegeId) {
        if (collegeId == null || collegeMapper.selectById(collegeId) == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "所属学院不存在");
        }
    }

    /**
     * 检查班主任是否存在，若不存在则抛出异常
     * @param teacherId
     */
    private void requireTeacher(Long teacherId) {
        if (teacherId != null && teacherMapper.selectById(teacherId) == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "班主任不存在");
        }
    }

    /**
     * 获取教师名，若教师不存在则返回空字符串
     * @param teacherIds
     * @return
     */
    private Map<Long, String> teacherNames(Collection<Long> teacherIds) {
        // teacher_id 关联 teacher.id（spec/02-database.md §3），不是 user.id
        if (teacherIds.isEmpty()) {
            return Map.of();
        }
        // 先查 teacher，再查 user，避免 N+1 查询
        Map<Long, Teacher> teachers = teacherMapper.selectBatchIds(teacherIds).stream()
                .collect(Collectors.toMap(Teacher::getId, Function.identity()));
        Map<Long, String> userNames = namesById(
                userMapper.selectBatchIds(teachers.values().stream().map(Teacher::getUserId).collect(Collectors.toSet())),
                User::getId, User::getName);
        return teachers.values().stream()
                .collect(Collectors.toMap(Teacher::getId, t -> userNames.getOrDefault(t.getUserId(), "")));
    }

    /** 学生数按班级聚合；查询受 DataScope 约束，即统计口径与可见范围一致。 */
    /**
     * 统计班级下的学生数
     * @param classIds
     * @return
     */
    private Map<Long, Long> studentCountByClass(Collection<Long> classIds) {
        return studentMapper.selectList(Wrappers.<Student>lambdaQuery()
                        .select(Student::getClassId)
                        .in(Student::getClassId, classIds))
                .stream()
                .collect(Collectors.groupingBy(Student::getClassId, Collectors.counting()));
    }

    /**
     * 根据 id 获取 name，若不存在则不包含在结果中
     * @param rows
     * @param id
     * @param name
     * @return
     * @param <T>
     */
    private <T> Map<Long, String> namesById(List<T> rows, Function<T, Long> id, Function<T, String> name) {
        return rows.stream().collect(Collectors.toMap(id, name));
    }
}
