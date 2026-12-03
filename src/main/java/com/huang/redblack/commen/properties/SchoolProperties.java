package com.huang.redblack.commen.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 学校相关配置
 * <p>
 * 邮箱正则原先硬编码在 LoginServiceImpl 中，现移到配置文件，
 * 支持后续更换/扩展学校，不重启代码即可调整。
 * 对应 application.yaml：
 * <pre>
 * redblack:
 *   school:
 *     email-pattern: '^[0-9]{13}@stu\.hbnu\.edu\.cn$'
 * </pre>
 */
@Data
@ConfigurationProperties(prefix = "redblack.school")
public class SchoolProperties {

    /**
     * 学生邮箱正则（当前限定单一学校）
     */
    private String emailPattern = "^[0-9]{13}@stu\\.hbnu\\.edu\\.cn$";
}
