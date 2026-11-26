package com.music.player.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.music.player.common.Result;
import com.music.player.entity.BaseEntity;
import com.music.player.exception.BusinessException;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import javax.validation.Valid;
import java.util.Collections;
import java.util.List;

public abstract class BaseAdminCrudController<T extends BaseEntity> {

    protected final BaseMapper<T> mapper;

    protected BaseAdminCrudController(BaseMapper<T> mapper) {
        this.mapper = mapper;
    }

    protected List<String> searchFields() {
        return Collections.emptyList();
    }

    @GetMapping("/page")
    public Result<Page<T>> page(@RequestParam(defaultValue = "1") long current,
                                @RequestParam(defaultValue = "10") long size,
                                @RequestParam(required = false) String keyword,
                                @RequestParam(required = false) Integer status) {
        long safeCurrent = Math.max(current, 1);
        long safeSize = Math.min(Math.max(size, 1), 100);
        Page<T> page = new Page<T>(safeCurrent, safeSize);

        QueryWrapper<T> wrapper = new QueryWrapper<T>();
        if (StringUtils.hasText(keyword) && !searchFields().isEmpty()) {
            wrapper.and(w -> {
                boolean first = true;
                for (String field : searchFields()) {
                    if (first) {
                        w.like(field, keyword);
                        first = false;
                    } else {
                        w.or().like(field, keyword);
                    }
                }
            });
        }
        if (status != null) {
            wrapper.eq("status", status);
        }
        wrapper.orderByDesc("id");

        return Result.ok(mapper.selectPage(page, wrapper));
    }

    @GetMapping("/{id}")
    public Result<T> detail(@PathVariable Long id) {
        T entity = mapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(404, "数据不存在");
        }
        return Result.ok(entity);
    }

    @PostMapping
    public Result<T> create(@Valid @RequestBody T entity) {
        entity.setId(null);
        entity.setCreateTime(null);
        entity.setUpdateTime(null);
        mapper.insert(entity);
        return Result.ok(mapper.selectById(entity.getId()));
    }

    @PutMapping("/{id}")
    public Result<T> update(@PathVariable Long id, @Valid @RequestBody T entity) {
        if (mapper.selectById(id) == null) {
            throw new BusinessException(404, "数据不存在");
        }
        entity.setId(id);
        entity.setCreateTime(null);
        entity.setUpdateTime(null);
        mapper.updateById(entity);
        return Result.ok(mapper.selectById(id));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (mapper.deleteById(id) == 0) {
            throw new BusinessException(404, "数据不存在");
        }
        return Result.ok();
    }
}
