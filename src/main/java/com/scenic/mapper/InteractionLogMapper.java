package com.scenic.mapper;

import com.scenic.entity.InteractionLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface InteractionLogMapper {

    @Insert("insert into interaction_log(user_question,ai_answer,emotion_tag,create_time,spot_id) " +
            "values(#{userQuestion},#{aiAnswer},#{emotionTag},#{createTime},#{spotId})")
    int insert(InteractionLog log);

    @Select("SELECT COUNT(*) FROM interaction_log WHERE TO_DAYS(create_time) = TO_DAYS(NOW())")
    int countToday();

    @Select("SELECT COUNT(*) FROM interaction_log WHERE create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY)")
    int countWeek();

    @Select("SELECT user_question AS question, COUNT(*) AS cnt " +
            "FROM interaction_log " +
            "GROUP BY user_question " +
            "ORDER BY cnt DESC LIMIT 5")
    List<Map<String,Object>> hotQuestionTop5();

    @Select("SELECT emotion_tag AS tag, COUNT(*) AS num FROM interaction_log GROUP BY emotion_tag")
    List<Map<String,Object>> countEmotion();

    @Select("SELECT * FROM interaction_log ORDER BY create_time DESC")
    List<InteractionLog> listAllLog();

    @Select("SELECT DATE(create_time) as date, " +
            "SUM(CASE WHEN emotion_tag='积极' THEN 1 ELSE 0 END) as positive, " +
            "SUM(CASE WHEN emotion_tag='一般' THEN 1 ELSE 0 END) as normal, " +
            "SUM(CASE WHEN emotion_tag='消极' THEN 1 ELSE 0 END) as negative " +
            "FROM interaction_log " +
            "WHERE create_time >= DATE_SUB(NOW(), INTERVAL 7 DAY) " +
            "GROUP BY DATE(create_time) " +
            "ORDER BY date")
    List<Map<String,Object>> satisfactionTrend();
}