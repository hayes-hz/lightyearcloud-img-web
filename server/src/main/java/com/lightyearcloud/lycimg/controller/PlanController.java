package com.lightyearcloud.lycimg.controller;

import com.lightyearcloud.lycimg.common.CurrentUser;
import com.lightyearcloud.lycimg.common.Result;
import com.lightyearcloud.lycimg.dao.PlanDao;
import com.lightyearcloud.lycimg.dto.StatsVO;
import com.lightyearcloud.lycimg.entity.Plan;
import com.lightyearcloud.lycimg.service.StatsService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 套餐与统计接口（价格页 / 个人中心）。 */
@RestController
@RequestMapping("/api")
public class PlanController {

    private final PlanDao planDao;
    private final StatsService statsService;

    public PlanController(PlanDao planDao, StatsService statsService) {
        this.planDao = planDao;
        this.statsService = statsService;
    }

    /** 上架套餐列表（含免费版与订阅版，供价格页渲染）。 */
    @GetMapping("/plans")
    public Result<List<Plan>> plans() {
        return Result.ok(planDao.listActive());
    }

    /** 当前用户用量：图片数 / 占用空间 / 今日已用额度 / 额度上限。 */
    @GetMapping("/stats")
    public Result<StatsVO> stats(HttpServletRequest request) {
        return Result.ok(statsService.of(CurrentUser.id(request)));
    }
}