package com.ruoyi.system.domain.vo;

import java.util.List;

/**
 * 若依路由配置信息
 */
public class RouterVo {

    private String name;
    private String path;
    private boolean hidden;
    private String component;
    private String query;
    private MetaVo meta;
    private List<RouterVo> children;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }
    public boolean isHidden() { return hidden; }
    public void setHidden(boolean hidden) { this.hidden = hidden; }
    public String getComponent() { return component; }
    public void setComponent(String component) { this.component = component; }
    public String getQuery() { return query; }
    public void setQuery(String query) { this.query = query; }
    public MetaVo getMeta() { return meta; }
    public void setMeta(MetaVo meta) { this.meta = meta; }
    public List<RouterVo> getChildren() { return children; }
    public void setChildren(List<RouterVo> children) { this.children = children; }
}
