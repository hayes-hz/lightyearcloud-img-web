package com.lightyearcloud.lycimg.controller;

import com.lightyearcloud.lycimg.common.CurrentUser;
import com.lightyearcloud.lycimg.common.PageResult;
import com.lightyearcloud.lycimg.common.Result;
import com.lightyearcloud.lycimg.dto.BatchIdsRequest;
import com.lightyearcloud.lycimg.dto.ImageUpdateRequest;
import com.lightyearcloud.lycimg.dto.ImageVO;
import com.lightyearcloud.lycimg.service.ImageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/** 图片接口：上传 / 列表 / 详情 / 改名与分类 / 删除 / 批量操作。 */
@RestController
@RequestMapping("/api/images")
public class ImageController {

    private final ImageService imageService;

    public ImageController(ImageService imageService) {
        this.imageService = imageService;
    }

    /** 单张上传（批量由前端并发调用，天然支持进度与失败重试）。 */
    @PostMapping("/upload")
    public Result<ImageVO> upload(@RequestParam("file") MultipartFile file,
                                  @RequestParam(value = "private", defaultValue = "false") boolean isPrivate,
                                  @RequestParam(value = "compressed", defaultValue = "false") boolean compressed,
                                  @RequestParam(value = "albumId", required = false) Long albumId,
                                  HttpServletRequest request) {
        long userId = CurrentUser.id(request);
        return Result.ok(imageService.upload(userId, file, isPrivate, compressed, albumId, CurrentUser.ip(request)));
    }

    /** 列表：分类 / 可见性 / 关键字 / 排序 / 分页。 */
    @GetMapping
    public Result<PageResult<ImageVO>> list(@RequestParam(required = false) Long albumId,
                                            @RequestParam(required = false) String visibility,
                                            @RequestParam(required = false) String search,
                                            @RequestParam(required = false) String sort,
                                            @RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "30") int size,
                                            HttpServletRequest request) {
        return Result.ok(imageService.list(CurrentUser.id(request), albumId, visibility, search, sort, page, size));
    }

    @GetMapping("/{id}")
    public Result<ImageVO> get(@PathVariable long id, HttpServletRequest request) {
        return Result.ok(imageService.get(CurrentUser.id(request), id));
    }

    /** 重命名 / 移动分类（albumId=0 表示移回默认）/ 私密切换；字段可只传部分。 */
    @PatchMapping("/{id}")
    public Result<ImageVO> update(@PathVariable long id,
                                  @RequestBody ImageUpdateRequest req,
                                  HttpServletRequest request) {
        return Result.ok(imageService.update(CurrentUser.id(request), id, req));
    }

    @DeleteMapping("/{id}")
    public Result<Map<String, Integer>> delete(@PathVariable long id, HttpServletRequest request) {
        int n = imageService.delete(CurrentUser.id(request), id);
        return Result.ok(Map.of("deleted", n));
    }

    @PostMapping("/batch-delete")
    public Result<Map<String, Integer>> batchDelete(@Valid @RequestBody BatchIdsRequest req,
                                                   HttpServletRequest request) {
        int n = imageService.batchDelete(CurrentUser.id(request), req.ids());
        return Result.ok(Map.of("deleted", n));
    }

    @PostMapping("/batch-move")
    public Result<Map<String, Integer>> batchMove(@Valid @RequestBody BatchIdsRequest req,
                                                 HttpServletRequest request) {
        int n = imageService.batchMove(CurrentUser.id(request), req.ids(), req.albumId());
        return Result.ok(Map.of("moved", n));
    }
}