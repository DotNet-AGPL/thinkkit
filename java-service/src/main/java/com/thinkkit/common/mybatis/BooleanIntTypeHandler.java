package com.thinkkit.common.mybatis;

import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Boolean ↔ 0/1 映射。
 *
 * <p>两端数据库都把布尔列存成整数（SQLite 原生如此；PostgreSQL 侧 init-pg.sql 也用
 * {@code INTEGER}，以便和 {@code @TableLogic deleted=0}、手写 {@code deleted = 0} 等 SQL 保持一致），
 * 所以 MyBatis 不能用默认的 {@code BooleanTypeHandler}（它会 {@code setBoolean}，
 * PostgreSQL 的 INTEGER 列会直接报类型不匹配）。</p>
 *
 * <p>注册方式：{@code mybatis-plus.type-handlers-package}。</p>
 */
@MappedTypes(Boolean.class)
public class BooleanIntTypeHandler extends BaseTypeHandler<Boolean> {

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, Boolean parameter, JdbcType jdbcType)
            throws SQLException {
        ps.setInt(i, parameter ? 1 : 0);
    }

    @Override
    public Boolean getNullableResult(ResultSet rs, String columnName) throws SQLException {
        var value = rs.getInt(columnName);
        return rs.wasNull() ? null : value != 0;
    }

    @Override
    public Boolean getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        var value = rs.getInt(columnIndex);
        return rs.wasNull() ? null : value != 0;
    }

    @Override
    public Boolean getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        var value = cs.getInt(columnIndex);
        return cs.wasNull() ? null : value != 0;
    }
}
