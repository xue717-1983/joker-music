package cn.edu.seig.jokermusic.mapper;

import cn.edu.seig.jokermusic.model.entity.Comment;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author sunpingli
 * @since 2025-01-09
 */
@Mapper
public interface CommentMapper extends BaseMapper<Comment> {

    @Update("UPDATE tb_comment SET like_count = COALESCE(like_count, 0) + 1 WHERE id = #{commentId}")
    int incrementLikeCount(@Param("commentId") Long commentId);

    @Update("UPDATE tb_comment SET like_count = GREATEST(COALESCE(like_count, 0) - 1, 0) WHERE id = #{commentId}")
    int decrementLikeCount(@Param("commentId") Long commentId);

}
