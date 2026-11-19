package cn.edu.seig.jokermusic.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Set;

@Mapper
public interface CommentLikeMapper {

    @Insert("INSERT IGNORE INTO tb_comment_like (comment_id, user_id, create_time) VALUES (#{commentId}, #{userId}, NOW())")
    int insertLike(@Param("commentId") Long commentId, @Param("userId") Long userId);

    @Delete("DELETE FROM tb_comment_like WHERE comment_id = #{commentId} AND user_id = #{userId}")
    int deleteLike(@Param("commentId") Long commentId, @Param("userId") Long userId);

    @Select({
            "<script>",
            "SELECT comment_id FROM tb_comment_like WHERE user_id = #{userId} AND comment_id IN",
            "<foreach collection='commentIds' item='commentId' open='(' separator=',' close=')'>",
            "#{commentId}",
            "</foreach>",
            "</script>"
    })
    Set<Long> getLikedCommentIds(@Param("userId") Long userId,
                                 @Param("commentIds") List<Long> commentIds);
}
