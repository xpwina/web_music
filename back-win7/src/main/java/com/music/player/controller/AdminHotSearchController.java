package com.music.player.controller;

import com.music.player.entity.HotSearch;
import com.music.player.mapper.HotSearchMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/api/admin/hot-searches")
public class AdminHotSearchController extends BaseAdminCrudController<HotSearch> {

    public AdminHotSearchController(HotSearchMapper mapper) {
        super(mapper);
    }

    @Override
    protected List<String> searchFields() {
        return Collections.singletonList("keyword");
    }
}
