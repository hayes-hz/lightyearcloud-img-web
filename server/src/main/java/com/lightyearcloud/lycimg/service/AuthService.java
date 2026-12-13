package com.lightyearcloud.lycimg.service;

import com.lightyearcloud.lycimg.common.BizException;
import com.lightyearcloud.lycimg.config.JwtUtil;
import com.lightyearcloud.lycimg.dao.UserDao;
import com.lightyearcloud.lycimg.dto.LoginRequest;
import com.lightyearcloud.lycimg.dto.LoginResponse;
import com.lightyearcloud.lycimg.dto.RegisterRequest;
import com.lightyearcloud.lycimg.dto.UserVO;
import com.lightyearcloud.lycimg.entity.User;
import com.lightyearcloud.lycimg.entity.UserLevel;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** 注册 / 登录 / 当前用户。 */
@Service
public class AuthService {

    private final UserDao userDao;
    private final JwtUtil jwt;

    public AuthService(UserDao userDao, JwtUtil jwt) {
        this.userDao = userDao;
        this.jwt = jwt;
    }

    public LoginResponse register(RegisterRequest req) {
        if (userDao.existsUsername(req.username())) {
            throw new BizException("用户名已被占用");
        }
        User u = new User();
        u.setUsername(req.username().trim());
        u.setPasswordHash(BCrypt.hashpw(req.password(), BCrypt.gensalt()));
        u.setEmail(StringUtils.hasText(req.email()) ? req.email().trim() : null);
        long id;
        try {
            id = userDao.insert(u);
        } catch (DuplicateKeyException e) {
            throw new BizException("邮箱已被占用");
        }
        User saved = userDao.findById(id).orElseThrow(() -> new BizException("注册失败，请重试"));
        return new LoginResponse(jwt.issue(id), toVO(saved));
    }

    public LoginResponse login(LoginRequest req) {
        User u = userDao.findByUsername(req.username().trim())
                .orElseThrow(() -> new BizException("用户名或密码错误"));
        if (!BCrypt.checkpw(req.password(), u.getPasswordHash())) {
            throw new BizException("用户名或密码错误");
        }
        if (u.getStatus() == null || u.getStatus() != 1) {
            throw new BizException("账号状态异常，请联系管理员");
        }
        userDao.updateLastLogin(u.getId());
        return new LoginResponse(jwt.issue(u.getId()), toVO(u));
    }

    public UserVO me(long userId) {
        User u = userDao.findById(userId).orElseThrow(() -> new BizException(4010, "用户不存在"));
        return toVO(u);
    }

    /** 组装用户视图：按 xp 计算段位（与 user_levels 预置数据对应）。 */
    private UserVO toVO(User u) {
        UserLevel lv = userDao.findLevelByXp(u.getXp() == null ? 0 : u.getXp()).orElse(null);
        return new UserVO(
                String.valueOf(u.getId()),
                u.getUsername(),
                u.getEmail(),
                u.getXp() == null ? 0 : u.getXp(),
                u.getLevelId(),
                lv == null ? "新手" : lv.getName(),
                lv == null ? "gray-400" : lv.getBadgeColor(),
                u.getCreatedAt()
        );
    }
}