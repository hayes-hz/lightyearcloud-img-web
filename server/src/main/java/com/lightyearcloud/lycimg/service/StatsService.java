package com.lightyearcloud.lycimg.service;

import com.lightyearcloud.lycimg.dao.ImageDao;
import com.lightyearcloud.lycimg.dao.PlanDao;
import com.lightyearcloud.lycimg.dao.UsageLogDao;
import com.lightyearcloud.lycimg.dto.StatsVO;
import com.lightyearcloud.lycimg.entity.Plan;
import org.springframework.stereotype.Service;

/** 个人中心用量统计。 */
@Service
public class StatsService {

    private final ImageDao imageDao;
    private final UsageLogDao usageLogDao;
    private final PlanDao planDao;

    public StatsService(ImageDao imageDao, UsageLogDao usageLogDao, PlanDao planDao) {
        this.imageDao = imageDao;
        this.usageLogDao = usageLogDao;
        this.planDao = planDao;
    }

    public StatsVO of(long userId) {
        Plan free = planDao.findById(1).orElse(null);
        return new StatsVO(
                imageDao.count(userId, null, null, null),
                imageDao.sumSize(userId),
                usageLogDao.countToday(userId, "upload"),
                free == null ? 0 : free.getQuota(),
                free == null ? "day" : free.getQuotaPeriod()
        );
    }
}