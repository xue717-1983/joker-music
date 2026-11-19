package cn.edu.seig.jokermusic.mapper;

import cn.edu.seig.jokermusic.model.entity.Feedback;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author sunpingli
 * @since 2025-01-09
 */
@Mapper
public interface FeedbackMapper extends BaseMapper<Feedback> {

    @Update("UPDATE tb_feedback SET status = #{status}, admin_reply = #{adminReply}, " +
            "handled_by = #{handledBy}, handled_time = #{handledTime} WHERE id = #{feedbackId}")
    int updateHandling(@Param("feedbackId") Long feedbackId,
                       @Param("status") Integer status,
                       @Param("adminReply") String adminReply,
                       @Param("handledBy") Long handledBy,
                       @Param("handledTime") LocalDateTime handledTime);

}
