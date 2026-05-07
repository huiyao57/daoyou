package com.scenic.mapper;
import com.scenic.entity.AdminUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;


@Mapper
public interface AdminUserMapper {
    /**
     * 根据用户名查询管理员信息
     * 注意：请确保数据库中 username 字段已设置唯一索引，防止抛出 TooManyResultsException
     */
    @Select("SELECT * FROM admin_user WHERE username = #{username}")
    AdminUser findByUsername(@Param("username") String username);
}
