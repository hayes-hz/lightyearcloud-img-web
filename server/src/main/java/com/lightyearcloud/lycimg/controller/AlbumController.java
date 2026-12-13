package com.lightyearcloud.lycimg.controller;

import com.lightyearcloud.lycimg.common.CurrentUser;
import com.lightyearcloud.lycimg.common.Result;
import com.lightyearcloud.lycimg.dto.AlbumVO;
import com.lightyearcloud.lycimg.service.AlbumService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 分类（相册）接口。 */
@RestController
@RequestMapping("/api/albums")
public class AlbumController {

    private final AlbumService albumService;

    public AlbumController(AlbumService albumService) {
        this.albumService = albumService;
    }

    @GetMapping
    public Result<List<AlbumVO>> list(HttpServletRequest request) {
        return Result.ok(albumService.list(CurrentUser.id(request)));
    }

    @PostMapping
    public Result<AlbumVO> create(@RequestBody Map<String, String> body, HttpServletRequest request) {
        return Result.ok(albumService.create(CurrentUser.id(request), body.get("name")));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable long id, HttpServletRequest request) {
        albumService.delete(CurrentUser.id(request), id);
        return Result.ok();
    }
}