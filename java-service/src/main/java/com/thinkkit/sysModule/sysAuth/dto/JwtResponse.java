package com.thinkkit.sysModule.sysAuth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * JWT认证响应DTO
 */
@Data
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "JWT认证响应DTO")
public class JwtResponse {

    /**
     * 访问令牌
     */
    @Schema(description = "访问令牌")
    private String token;
    
    /**
     * 令牌类型
     */
    @Schema(description = "令牌类型")
    private String type = "Bearer";
    
        /**
     * 用户编码（业务主键）
     */
    @Schema(description = "用户编码")
    private String userCode;

    /**
     * 用户名/姓名
     */
    @Schema(description = "用户名")
    private String username;

    /**
     * 昵称
     */
    @Schema(description = "昵称")
    private String nickname;
    
    /**
     * 是否需要绑定手机号
     */
    @Schema(description = "是否需要绑定手机号")
    private Boolean needBind;

    /**
     * 微信OpenID
     */
    @Schema(description = "微信OpenID")
    private String openId;

    /**
     * 微信UnionID
     */
    @Schema(description = "微信UnionID")
    private String unionId;

    /**
     * 微信会话密钥
     */
    @Schema(description = "微信会话密钥")
    private String sessionKey;

    /**
     * 是否为超级管理员
     */
    @Schema(description = "是否为超级管理员")
    private Boolean isAdmin;

    public JwtResponse(String token, String userCode, String username) {
        this.token = token;
        this.userCode = userCode;
        this.username = username;
    }
}
