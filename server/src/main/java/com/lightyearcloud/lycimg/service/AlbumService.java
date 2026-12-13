package com.lightyearcloud.lycimg.service;

import com.lightyearcloud.lycimg.common.BizException;
import com.lightyearcloud.lycimg.dao.AlbumDao;
import com.lightyearcloud.lycimg.dto.AlbumVO;
import com.lightyearcloud.lycimg.entity.Album;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/** 分类（相册）管理：列表 / 新建 / 删除。 */
@Service
public class AlbumService {

    private final AlbumDao albumDao;

    public AlbumService(AlbumDao albumDao) {
        this.albumDao = albumDao;
    }

    public List<AlbumVO> list(long userId) {
        return albumDao.listByUser(userId).stream()
                .map(a -> new AlbumVO(String.valueOf(a.getId()), a.getName(), a.getDescription(),
                        albumDao.countImages(a.getId()),
                        a.getCreatedAt() == null ? null : a.getCreatedAt().toString()))
                .toList();
    }

    @Transactional
    public AlbumVO create(long userId, String rawName) {
        String name = rawName == null ? "" : rawName.trim();
        if (!StringUtils.hasText(name)) {
            throw new BizException("分类名称不能为空");
        }
        if (name.length() > 100) {
            throw new BizException("分类名称过长（最多 100 字）");
        }
        if ("默认".equals(name)) {
            throw new BizException("「默认」为内置分类，无需创建");
        }
        if (albumDao.findByUserAndName(userId, name).isPresent()) {
            throw new BizException("分类已存在");
        }
        long id;
        try {
            id = albumDao.insert(userId, name, null);
        } catch (DuplicateKeyException e) {
            throw new BizException("分类已存在");
        }
        Album a = albumDao.findById(id).orElseThrow(() -> new BizException("创建失败，请重试"));
        return new AlbumVO(String.valueOf(a.getId()), a.getName(), a.getDescription(), 0,
                a.getCreatedAt() == null ? null : a.getCreatedAt().toString());
    }

    /** 删除分类：仅解除图片与分类的关联，图片本体保留（回到「默认」）。 */
    @Transactional
    public void delete(long userId, long albumId) {
        Album a = albumDao.findById(albumId)
                .filter(x -> x.getUserId() == userId)
                .orElseThrow(() -> new BizException("分类不存在"));
        albumDao.deleteById(a.getId());
    }
}