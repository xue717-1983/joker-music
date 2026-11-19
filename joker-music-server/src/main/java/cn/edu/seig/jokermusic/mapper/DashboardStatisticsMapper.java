package cn.edu.seig.jokermusic.mapper;

import cn.edu.seig.jokermusic.model.vo.DailyCountVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface DashboardStatisticsMapper {

    @Select("SELECT DATE(create_time) AS trendDate, COUNT(*) AS total " +
            "FROM tb_user WHERE create_time >= #{startDate} AND create_time < #{endDateExclusive} " +
            "GROUP BY DATE(create_time)")
    List<DailyCountVO> countUserRegistrations(@Param("startDate") LocalDate startDate,
                                              @Param("endDateExclusive") LocalDate endDateExclusive);

    @Select("SELECT DATE(create_time) AS trendDate, COUNT(*) AS total " +
            "FROM tb_feedback WHERE create_time >= #{startDate} AND create_time < #{endDateExclusive} " +
            "GROUP BY DATE(create_time)")
    List<DailyCountVO> countFeedbackSubmissions(@Param("startDate") LocalDate startDate,
                                                @Param("endDateExclusive") LocalDate endDateExclusive);
}
