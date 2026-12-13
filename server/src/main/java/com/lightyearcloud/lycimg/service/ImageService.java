package com.lightyearcloud.lycimg.service;

import com.lightyearcloud.lycimg.common.BizException;
import com.lightyearcloud.lycimg.common.PageResult;
import com.lightyearcloud.lycimg.dao.AlbumDao;
import com.lightyearcloud.lycimg.dao.ImageDao;
import com.lightyearcloud.lycimg.dao.PlanDao;
import com.lightyearcloud.lycimg.dao.UsageLogDao;
import com.lightyearcloud.lycimg.dao.UserDao;
import com.lightyearcloud.lycimg.dto.ImageUpdateRequest;
import com.lightyearcloud.lycimg.dto.ImageVO;
import com.lightyearcloud.lycimg.entity.Image;
import com.lightyearcloud.lycimg.entity.Plan;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** 图片上传 / 列表 / 改名 / 分类 / 删除。 */
@Service
public class ImageService {

    /** 与前端一致：单图 20MB。 */
    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp", "image/gif", "image/svg+xml");

    private static final Map<String, String> SORT_MAP = Map.of(
            "newest", "i.created_at DESC",
            "oldest", "i.created_at ASC",
            "name-asc", "i.original_name ASC",
            "name-desc", "i.original_name DESC",
            "size-smallest", "i.file_size ASC",
            "size-largest", "i.file_size DESC"
    );

    private final ImageDao imageDao;
    private final AlbumDao albumDao;
    private final UserDao userDao;
    private final PlanDao planDao;
    private final UsageLogDao usageLogDao;
    private final Path uploadPath;

    public ImageService(ImageDao imageDao, AlbumDao albumDao, UserDao userDao,
                        PlanDao planDao, UsageLogDao usageLogDao, Path uploadPath) {
        this.imageDao = imageDao;
        this.albumDao = albumDao;
        this.userDao = userDao;
        this.planDao = planDao;
        this.usageLogDao = usageLogDao;
        this.uploadPath = uploadPath;
    }

    /** 上传单张：校验 → 去重（哈希秒传）→ 落盘 → 入库 → 记额度/经验。 */
    @Transactional
    public ImageVO upload(long userId, MultipartFile file, boolean isPrivate, boolean compressed,
                          Long albumId, String ip) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择要上传的图片");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BizException("「" + file.getOriginalFilename() + "」超过 20MB 限制");
        }
        String mime = file.getContentType();
        if (mime == null || !ALLOWED_TYPES.contains(mime)) {
            throw new BizException("仅支持 JPG / PNG / WEBP / GIF / SVG 格式");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (Exception e) {
            throw new BizException("读取上传文件失败");
        }

        // 说明：file_hash 在 SQL 设计中带全局唯一约束（uk_file_hash），
        // 因此哈希计算加入用户维度，实现「同一用户重复上传秒传」，同时不阻塞其他用户上传相同文件。
        String hash = sha256(bytes, userId);
        Optional<Image> dup = imageDao.findByHash(hash);
        if (dup.isPresent()) {
            // 重复上传：直接复用已有记录，不再占用存储与额度
            return imageDao.findByIdAndUser(dup.get().getId(), userId)
                    .map(this::toVO)
                    .orElseThrow(() -> new BizException("读取历史记录失败"));
        }

        checkQuota(userId);

        String ext = guessExt(file.getOriginalFilename(), mime);
        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        try {
            Files.write(uploadPath.resolve(storedName), bytes);
        } catch (Exception e) {
            throw new BizException("保存文件失败：" + e.getMessage());
        }

        int[] dim = readDimension(bytes);

        Image img = new Image();
        img.setUserId(userId);
        img.setFilename(storedName);
        img.setOriginalName(StringUtils.hasText(file.getOriginalFilename())
                ? file.getOriginalFilename() : storedName);
        img.setFileHash(hash);
        img.setFileSize(file.getSize());
        img.setMimeType(mime);
        img.setWidth(dim[0] > 0 ? dim[0] : null);
        img.setHeight(dim[1] > 0 ? dim[1] : null);
        img.setStoragePath(uploadPath.resolve(storedName).toString());
        img.setUrl("/files/" + storedName);
        img.setIsPrivate(isPrivate ? 1 : 0);
        img.setIsCompressed(compressed ? 1 : 0);
        img.setUploadIp(ip);

        long imageId = imageDao.insert(img);
        if (albumId != null) {
            albumDao.moveImage(imageId, requireOwnAlbum(userId, albumId));
        }
        usageLogDao.log(userId, imageId, "upload", 1, ip);
        userDao.addXp(userId, 1);

        return imageDao.findByIdAndUser(imageId, userId).map(this::toVO)
                .orElseThrow(() -> new BizException("上传成功但读取记录失败"));
    }

    public PageResult<ImageVO> list(long userId, Long albumId, String visibility, String search,
                                    String sort, int page, int size) {
        Boolean isPrivate = switch (visibility == null ? "" : visibility) {
            case "private" -> Boolean.TRUE;
            case "public" -> Boolean.FALSE;
            default -> null;
        };
        String orderBy = SORT_MAP.getOrDefault(sort == null ? "" : sort, SORT_MAP.get("newest"));
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 1);

        List<ImageVO> rows = imageDao.list(userId, albumId, isPrivate, search, orderBy, safePage, safeSize)
                .stream().map(this::toVO).toList();
        long total = imageDao.count(userId, albumId, isPrivate, search);
        return new PageResult<>(rows, total, safePage, safeSize);
    }

    public ImageVO get(long userId, long imageId) {
        return imageDao.findByIdAndUser(imageId, userId).map(this::toVO)
                .orElseThrow(() -> new BizException("图片不存在"));
    }

    /** 更新元信息：重命名 / 移动分类（albumId=0 表示移回「默认」）/ 私密切换。 */
    @Transactional
    public ImageVO update(long userId, long imageId, ImageUpdateRequest req) {
        ImageDao.ImageRow row = imageDao.findByIdAndUser(imageId, userId)
                .orElseThrow(() -> new BizException("图片不存在"));

        String name = StringUtils.hasText(req.name()) ? req.name().trim() : row.image().getOriginalName();
        if (name.length() > 255) {
            throw new BizException("文件名过长");
        }
        int priv = req.isPrivate() != null
                ? (req.isPrivate() ? 1 : 0)
                : (row.image().getIsPrivate() == null ? 0 : row.image().getIsPrivate());
        imageDao.updateMeta(imageId, userId, name, priv);

        if (req.albumId() != null) {
            if (req.albumId() == 0L) {
                albumDao.moveImage(imageId, null);
            } else {
                albumDao.moveImage(imageId, requireOwnAlbum(userId, req.albumId()));
            }
        }
        return imageDao.findByIdAndUser(imageId, userId).map(this::toVO)
                .orElseThrow(() -> new BizException("图片不存在"));
    }

    @Transactional
    public int delete(long userId, long imageId) {
        int n = imageDao.softDelete(List.of(imageId), userId);
        if (n == 0) {
            throw new BizException("图片不存在或已删除");
        }
        return n;
    }

    @Transactional
    public int batchDelete(long userId, List<Long> ids) {
        int n = imageDao.softDelete(ids, userId);
        if (n == 0) {
            throw new BizException("所选图片不存在或已删除");
        }
        return n;
    }

    @Transactional
    public int batchMove(long userId, List<Long> ids, Long albumId) {
        Long target = albumId == null || albumId == 0L ? null : requireOwnAlbum(userId, albumId);
        for (Long id : ids) {
            imageDao.findByIdAndUser(id, userId)
                    .orElseThrow(() -> new BizException("包含不存在的图片：" + id));
        }
        albumDao.moveImages(ids, target);
        return ids.size();
    }

    /**
     * 额度校验：无有效订阅时按免费版（plans.id=1，100 次/日）计算。
     * 订阅体系（subscriptions 表）落地后可在此替换为按订阅套餐取额度。
     */
    private void checkQuota(long userId) {
        Plan free = planDao.findById(1).orElse(null);
        if (free == null) return;
        long used = usageLogDao.countToday(userId, "upload");
        if (used >= free.getQuota()) {
            throw new BizException("今日上传额度已用完（" + free.getQuota() + " 次/日），升级套餐可提升额度");
        }
    }

    private Long requireOwnAlbum(long userId, long albumId) {
        return albumDao.findById(albumId)
                .filter(a -> a.getUserId() == userId)
                .orElseThrow(() -> new BizException("分类不存在"))
                .getId();
    }

    private ImageVO toVO(ImageDao.ImageRow row) {
        return ImageVO.of(row.image(), row.albumName(),
                row.albumId() == null ? null : String.valueOf(row.albumId()));
    }

    private static String sha256(byte[] bytes, long userId) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(bytes);
            md.update((":" + userId).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(md.digest());
        } catch (Exception e) {
            throw new BizException("计算文件哈希失败");
        }
    }

    private static int[] readDimension(byte[] bytes) {
        try {
            BufferedImage bi = ImageIO.read(new ByteArrayInputStream(bytes));
            return bi == null ? new int[]{0, 0} : new int[]{bi.getWidth(), bi.getHeight()};
        } catch (Exception e) {
            // WebP / SVG 等 ImageIO 不支持的格式，宽高留给前端兜底展示
            return new int[]{0, 0};
        }
    }

    private static String guessExt(String originalName, String mime) {
        if (StringUtils.hasText(originalName) && originalName.contains(".")) {
            String ext = originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase();
            if (ext.matches("[a-z0-9]{1,5}")) return ext;
        }
        return switch (mime) {
            case "image/jpeg" -> "jpg";
            case "image/webp" -> "webp";
            case "image/gif" -> "gif";
            case "image/svg+xml" -> "svg";
            default -> "png";
        };
    }
}