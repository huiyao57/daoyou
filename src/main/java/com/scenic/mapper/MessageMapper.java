package com.scenic.mapper;

import com.scenic.entity.Message;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface MessageMapper {

    @Select("SELECT * FROM message ORDER BY create_time DESC")
    List<Message> findAll();

    @Insert("INSERT INTO message(username, phone, content, create_time) VALUES(#{username}, #{phone}, #{content}, now())")
    int add(Message message);

    @Delete("DELETE FROM message WHERE id = #{id}")
    int deleteById(Integer id);
}