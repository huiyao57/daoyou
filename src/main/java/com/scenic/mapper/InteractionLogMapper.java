package com.scenic.mapper;

import com.scenic.entity.InteractionLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface InteractionLogMapper {

    // 插入对话日志（你要的插入方法，已经正确写好）
    @Insert("insert into interaction_log(user_question,ai_answer,emotion_tag,create_time,spot_id) " +
            "values(#{userQuestion},#{aiAnswer},#{emotionTag},#{createTime},#{spotId})")
    int insert(InteractionLog log);

    // 今日对话统计
    @Select("SELECT COUNT(*) FROM interaction_log WHERE TO_DAYS(create_time) = TO_DAYS(NOW())")
    int countToday();

    // 热门问题 TOP5
    @Select("SELECT user_question AS question, COUNT(*) AS count " +
            "FROM interaction_log " +
            "GROUP BY user_question " +
            "ORDER BY count DESC LIMIT 5")
    List<Map<String,Object>> hotQuestionTop5();

    // 情感统计
    @Select("SELECT emotion_tag AS tag, COUNT(*) AS num FROM interaction_log GROUP BY emotion_tag")
    List<Map<String,Object>> countEmotion();

    // 查询所有日志
    @Select("SELECT * FROM interaction_log ORDER BY create_time DESC")
    List<InteractionLog> listAllLog();
}