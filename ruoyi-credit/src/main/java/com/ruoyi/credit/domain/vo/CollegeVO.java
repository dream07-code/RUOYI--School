package com.ruoyi.credit.domain.vo;

public class CollegeVO {

    private Long id;
    private String name;

    public CollegeVO(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
