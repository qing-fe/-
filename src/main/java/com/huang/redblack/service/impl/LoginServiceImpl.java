package com.huang.redblack.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.huang.redblack.commen.constant.ExceptionConstant;
import com.huang.redblack.commen.constant.MessageConstant;
import com.huang.redblack.commen.constant.TimeConstant;
import com.huang.redblack.commen.constant.UserAuthLogsConstant;
import com.huang.redblack.commen.constant.VerifyCodeSceneConstant;
import com.huang.redblack.commen.exception.BusinessException;
import com.huang.redblack.commen.key.RedisKey;
import com.huang.redblack.commen.properties.SchoolProperties;
import com.huang.redblack.mapper.LoginMapper;
import com.huang.redblack.mapper.UserAuthLogsMapper;
import com.huang.redblack.mapper.UsersMapper;
import com.huang.redblack.pojo.dto.UserDTO;
import com.huang.redblack.pojo.entity.UserAuthLogs;
import com.huang.redblack.pojo.entity.Users;
import com.huang.redblack.pojo.vo.TokenVO;
import com.huang.redblack.service.LoginService;
import com.huang.redblack.service.TokenService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * @author Admin
 * @description 针对表【users(用户表)】的数据库操作Service实现
 * @createDate 2026-11-24 22:46:56
 */
@Service
@Slf4j
public class LoginServiceImpl extends ServiceImpl<UsersMapper, Users> implements LoginService {
    // 邮箱正则已移入配置 redblack.school.email-pattern（见 SchoolProperties），不再硬编码
    private static final SecureRandom RANDOM = new SecureRandom();

    @Autowired
    private RedisTemplate<String, String> redisTemplate;
    @Autowired
    private LoginMapper loginMapper;
    @Autowired
    private UserAuthLogsMapper userAuthLogsMapper;
    @Autowired
    private TokenService tokenService;
    @Autowired
    private SchoolProperties schoolProperties;


    @Override
    @Operation(summary = "邮箱验证码登录")
    public TokenVO loginByEmail(UserDTO userDTO) {
        String email = userDTO.getEmail();
        String verifyCode = userDTO.getVerifyCode();

        // 日志
        UserAuthLogs userAuthLogs = new UserAuthLogs();
        userAuthLogs.setEmail(email);
        userAuthLogs.setOperation(UserAuthLogsConstant.LOGIN);
        userAuthLogs.setCreated_at(LocalDateTime.now());

        try {
            // 1. 基础判空
            if (email == null || verifyCode == null) {
                throw new BusinessException(ExceptionConstant.BAD_REQUEST, MessageConstant.VERIFY_CODE_ERROR);
            }

            // 2. 校验验证码（登录场景）
            String codeKey = buildVerifyCodeKey(email, VerifyCodeSceneConstant.LOGIN);
            String redisCode = redisTemplate.opsForValue().get(codeKey);
            if (redisCode == null) {
                throw new BusinessException(ExceptionConstant.BAD_REQUEST, MessageConstant.VERIFY_CODE_EXPIRED);
            }
            if (!verifyCode.equals(redisCode)) {
                throw new BusinessException(ExceptionConstant.BAD_REQUEST, MessageConstant.VERIFY_CODE_ERROR);
            }

            // 3. 校验通过后立即删除验证码（一次性使用）
            redisTemplate.delete(codeKey);

            // 4. 校验用户是否存在
            Users user = lambdaQuery().eq(Users::getEmail, email).one();
            if (Objects.isNull(user)) {
                throw new BusinessException(ExceptionConstant.NOT_FOUND, ExceptionConstant.MSG_USER_NOT_FOUND);
            }

            // 5. 登录
            TokenVO tokenVO = tokenService.login(user.getEmail());

            // 记录登录成功日志
            userAuthLogs.setResult(UserAuthLogsConstant.SUCCESS);
            userAuthLogs.setUser_id(user.getId());
            userAuthLogsMapper.insert(userAuthLogs);

            return tokenVO;
        } catch (RuntimeException e) {
            // 记录登录失败日志
            userAuthLogs.setResult(UserAuthLogsConstant.FAIL);
            userAuthLogs.setFail_reason(e.getMessage());
            userAuthLogsMapper.insert(userAuthLogs);
            throw e;
        }
    }



    @Override
    @Operation(summary = "密码登录")
    public String loginByPassword(UserDTO userDTO) {
        // TODO 密码登录

        return null;
    }

    @Override
    @Operation(summary = "注册")
    public TokenVO register(UserDTO userDTO) {
        String email = userDTO.getEmail();
        String verifyCode = userDTO.getVerifyCode();

        // 日志
        UserAuthLogs userAuthLogs = new UserAuthLogs();
        userAuthLogs.setEmail(email);
        userAuthLogs.setOperation(UserAuthLogsConstant.REGISTER);
        userAuthLogs.setCreated_at(LocalDateTime.now());

        try {
            // 1. 基础判空
            if (email == null || verifyCode == null) {
                throw new BusinessException(ExceptionConstant.BAD_REQUEST, MessageConstant.USERNAME_OR_PASSWORD_ERROR);
            }

            // 2. 邮箱格式检查（正则来自配置 redblack.school.email-pattern）
            if (!email.matches(schoolProperties.getEmailPattern())) {
                throw new BusinessException(ExceptionConstant.BAD_REQUEST, MessageConstant.EMAIL_FORMAT_ERROR);
            }

            // 3. 校验邮箱是否已注册（放在验证码消费之前，避免重复注册白白消耗验证码）
            Users existUser = lambdaQuery().eq(Users::getEmail, email).one();
            if (existUser != null) {
                throw new BusinessException(ExceptionConstant.CONFLICT, MessageConstant.EMAIL_ALREADY_EXISTS);
            }

            // 4. 校验验证码（注册场景）
            String codeKey = buildVerifyCodeKey(email, VerifyCodeSceneConstant.REGISTER);
            String redisCode = redisTemplate.opsForValue().get(codeKey);
            if (redisCode == null) {
                throw new BusinessException(ExceptionConstant.BAD_REQUEST, MessageConstant.VERIFY_CODE_EXPIRED);
            }
            if (!verifyCode.equals(redisCode)) {
                throw new BusinessException(ExceptionConstant.BAD_REQUEST, MessageConstant.VERIFY_CODE_ERROR);
            }
            // 5. 校验通过后立即删除验证码（一次性使用）
            redisTemplate.delete(codeKey);

            // 6. 创建用户
            Users newUser = new Users();
            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            String hash = encoder.encode(userDTO.getPassword());
            BeanUtil.copyProperties(userDTO, newUser);
            newUser.setPassword_hash(hash);
            // 注册即完成邮箱验证；默认身份为学生
            newUser.setEmail_verified(1);
            newUser.setRole(1);
            newUser.setStatus(1);
            // 昵称为空时自动生成“同学+4位随机数”，避免撞唯一索引（重试至多 5 次）
            if (newUser.getUsername() == null || newUser.getUsername().isBlank()) {
                newUser.setUsername(generateNickname());
            }
            newUser.setCreated_at(LocalDateTime.now());
            newUser.setUpdated_at(LocalDateTime.now());
            save(newUser);

            // 7. 登录并返回 Token
            TokenVO tokenVO = tokenService.login(newUser.getEmail());

            // 记录注册成功日志
            userAuthLogs.setResult(UserAuthLogsConstant.SUCCESS);
            userAuthLogs.setUser_id(newUser.getId());
            userAuthLogsMapper.insert(userAuthLogs);
            return tokenVO;
        } catch (RuntimeException e) {
            userAuthLogs.setResult(UserAuthLogsConstant.FAIL);
            userAuthLogs.setFail_reason(e.getMessage());
            userAuthLogsMapper.insert(userAuthLogs);
            throw e;
        }
    }


    @Override
    @Operation(summary = "发送验证码")
    public String sendCode(UserDTO userDTO) {
        // 1. 邮箱格式检查（正则来自配置 redblack.school.email-pattern）
        String email = userDTO.getEmail();
        if (email == null || !email.matches(schoolProperties.getEmailPattern())) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, MessageConstant.EMAIL_FORMAT_ERROR);
        }

        // 2. 场景判断（默认注册，兼容旧前端）
        String scene = userDTO.getScene();
        if (scene == null || scene.isBlank()) {
            scene = VerifyCodeSceneConstant.REGISTER;
        }
        if (!VerifyCodeSceneConstant.REGISTER.equals(scene)
                && !VerifyCodeSceneConstant.LOGIN.equals(scene)) {
            throw new BusinessException(ExceptionConstant.BAD_REQUEST, "验证码场景不合法");
        }

        // 3. 根据场景校验邮箱状态
        Users user = lambdaQuery().eq(Users::getEmail, email).one();
        if (VerifyCodeSceneConstant.REGISTER.equals(scene) && Objects.nonNull(user)) {
            // 注册场景：邮箱已存在则拒绝
            throw new BusinessException(ExceptionConstant.CONFLICT, MessageConstant.EMAIL_ALREADY_EXISTS);
        }
        if (VerifyCodeSceneConstant.LOGIN.equals(scene) && Objects.isNull(user)) {
            // 登录场景：邮箱不存在则拒绝
            throw new BusinessException(ExceptionConstant.NOT_FOUND, ExceptionConstant.MSG_USER_NOT_FOUND);
        }

        // 4. 生成验证码并存储（按场景隔离）
        String verifyCode = generateCode();
        redisTemplate.opsForValue().set(
                buildVerifyCodeKey(email, scene),
                verifyCode,
                TimeConstant.VERIFY_CODE_EXPIRE_TIME,
                TimeUnit.MINUTES
        );

        // TODO 发送验证码邮件
        log.info("已将验证码{}发送到邮箱{}（场景：{}）", verifyCode, email, scene);
        return verifyCode;
    }

    /**
     * 生成 6 位数字验证码
     */
    private String generateCode() {
        StringBuilder verifyCode = new StringBuilder(6);
        for (int i = 0; i < 6; i++) {
            verifyCode.append(RANDOM.nextInt(10));
        }
        return verifyCode.toString();
    }

    /**
     * 构造验证码 Redis Key：user:{email}:verify-code:{scene}
     */
    private String buildVerifyCodeKey(String email, String scene) {
        return RedisKey.USER + email + ":" + RedisKey.VERIFY_CODE + scene;
    }

    /**
     * 生成默认昵称“同学+4位随机数”，冲突时重试（至多 5 次）
     */
    private String generateNickname() {
        for (int i = 0; i < 5; i++) {
            String candidate = "同学" + (1000 + RANDOM.nextInt(9000));
            Long count = lambdaQuery().eq(Users::getUsername, candidate).count();
            if (count == null || count == 0) {
                return candidate;
            }
        }
        // 极端情况下用时间戳兜底
        return "同学" + System.currentTimeMillis() % 10000;
    }

}




