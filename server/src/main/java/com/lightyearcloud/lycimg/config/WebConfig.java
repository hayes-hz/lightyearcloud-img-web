package com.lightyearcloud.lycimg.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Web 配置：
 * 1. JWT 拦截器（仅保护 /api/**，放行注册登录与预检请求）；
 * 2. 全局 CORS（方便 uni-app / Electron 等跨平台客户端直连）；
 * 3. 本地上传目录映射为 /files/**；
 * 4. 暴露上传目录 Bean 供 Service 落盘使用。
 *
 * 路由说明：前端采用 hash 路由（/#/gallery），服务端只需处理 /、/assets/**、/files/** 与 /api/**，
 * 因此这里不做 SPA history 兜底——避免 `/**` 转发与静态资源相互递归。若改用 history 路由，
 * 应通过自定义 PathResourceResolver 实现兜底，而不是新增 @GetMapping("/**")。
 *
 * 注：接口返回的 ID 均为字符串（ImageVO/AlbumVO/UserVO），前端 JS 无大整数精度问题。
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;

    @Value("${lycimg.upload-dir:./uploads}")
    private String uploadDir;

    public WebConfig(AuthInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                // 仅放行注册与登录；/api/auth/me 仍需携带 token
                .excludePathPatterns("/api/auth/login", "/api/auth/register");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        File dir = Paths.get(uploadDir).toAbsolutePath().toFile();
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("无法创建上传目录: " + dir);
        }
        registry.addResourceHandler("/files/**")
                .addResourceLocations(dir.toURI().toString());
    }

    /** 上传目录绝对路径，供 Service 落盘使用。 */
    @Bean
    public Path uploadPath() {
        return Paths.get(uploadDir).toAbsolutePath();
    }
}
