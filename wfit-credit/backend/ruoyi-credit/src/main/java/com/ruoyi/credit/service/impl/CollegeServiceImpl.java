package com.ruoyi.credit.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ruoyi.credit.common.error.ErrorCode;
import com.ruoyi.credit.common.exception.BizException;
import com.ruoyi.credit.domain.dto.CollegeRequest;
import com.ruoyi.credit.domain.entity.College;
import com.ruoyi.credit.domain.entity.SchoolClass;
import com.ruoyi.credit.domain.entity.Student;
import com.ruoyi.credit.domain.vo.CollegeVO;
import com.ruoyi.credit.mapper.CollegeMapper;
import com.ruoyi.credit.mapper.SchoolClassMapper;
import com.ruoyi.credit.mapper.StudentMapper;
import com.ruoyi.credit.service.CollegeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CollegeServiceImpl implements CollegeService {

    private final CollegeMapper collegeMapper;
    private final SchoolClassMapper classMapper;
    private final StudentMapper studentMapper;

    public CollegeServiceImpl(CollegeMapper collegeMapper, SchoolClassMapper classMapper, StudentMapper studentMapper) {
        this.collegeMapper = collegeMapper;
        this.classMapper = classMapper;
        this.studentMapper = studentMapper;
    }

    /**
     * 获取学院列表
     * @return
     */
    @Override
    public List<CollegeVO> list() {
        return collegeMapper.selectList(Wrappers.<College>lambdaQuery().orderByAsc(College::getId))
                .stream()
                .map(c -> new CollegeVO(c.getId(), c.getName()))
                .toList();
    }

    /**
     * 创建学院
     * @param request
     * @return
     */
    @Override
    @Transactional
    public CollegeVO create(CollegeRequest request) {
        // 学院名称去除前后空格
        String name = request.getName().trim();
        // 检查学院名称是否重复
        if (collegeMapper.exists(Wrappers.<College>lambdaQuery().eq(College::getName, name))) {
            throw new BizException(ErrorCode.DUPLICATE_DATA, "学院已存在：" + name);
        }
        // 创建学院
        College college = new College();
        college.setName(name);
        collegeMapper.insert(college);
        return new CollegeVO(college.getId(), college.getName());
    }

    /**
     * 更新学院
     * @param id
     * @param request
     * @return
     */
    @Override
    @Transactional
    public CollegeVO update(Long id, CollegeRequest request) {
        // 检查学院是否存在
        College existing = require(id);
        // 学院名称去除前后空格
        String name = request.getName().trim();
        // 检查学院名称是否重复（排除当前学院）
        boolean duplicated = collegeMapper.exists(Wrappers.<College>lambdaQuery()
                .eq(College::getName, name)
                .ne(College::getId, id));
        // 如果重复，则抛出异常
        if (duplicated) {
            throw new BizException(ErrorCode.DUPLICATE_DATA, "学院已存在：" + name);
        }
        // 更新学院
        College update = new College();
        update.setId(existing.getId());
        update.setName(name);
        collegeMapper.updateById(update);
        return new CollegeVO(id, name);
    }

    /**
     * 删除学院
     * @param id
     */
    @Override
    @Transactional
    public void delete(Long id) {
        // 检查学院是否存在
        require(id);
        // 检查学院下是否存在班级或学生，如果存在，则抛出异常
        long classCount = classMapper.selectCount(Wrappers.<SchoolClass>lambdaQuery().eq(SchoolClass::getCollegeId, id));
        if (classCount > 0) {
            throw new BizException(ErrorCode.REFERENCE_EXISTS, "该学院下存在 " + classCount + " 个班级，请先处理班级数据");
        }
        long studentCount = studentMapper.selectCount(Wrappers.<Student>lambdaQuery().eq(Student::getCollegeId, id));
        if (studentCount > 0) {
            throw new BizException(ErrorCode.REFERENCE_EXISTS, "该学院下存在 " + studentCount + " 名学生，请先处理学生数据");
        }
        collegeMapper.deleteById(id);
    }

    /**
     * 检查学院是否存在，如果不存在则抛出异常
     * @param id
     * @return
     */
    private College require(Long id) {
        College college = collegeMapper.selectById(id);
        if (college == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "学院不存在");
        }
        return college;
    }
}
