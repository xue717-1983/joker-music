package cn.edu.seig.jokermusic.service.impl;

import cn.edu.seig.jokermusic.constant.JwtClaimsConstant;
import cn.edu.seig.jokermusic.constant.MessageConstant;
import cn.edu.seig.jokermusic.mapper.FeedbackMapper;
import cn.edu.seig.jokermusic.mapper.UserMapper;
import cn.edu.seig.jokermusic.model.dto.FeedbackDTO;
import cn.edu.seig.jokermusic.model.dto.FeedbackHandleDTO;
import cn.edu.seig.jokermusic.model.entity.Feedback;
import cn.edu.seig.jokermusic.model.entity.User;
import cn.edu.seig.jokermusic.enumeration.FeedbackStatusEnum;
import cn.edu.seig.jokermusic.result.PageResult;
import cn.edu.seig.jokermusic.result.Result;
import cn.edu.seig.jokermusic.service.IFeedbackService;
import cn.edu.seig.jokermusic.util.ThreadLocalUtil;
import cn.edu.seig.jokermusic.util.TypeConversionUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author sunpingli
 * @since 2025-01-09
 */
@Service
@CacheConfig(cacheNames = "feedbackCache")
public class FeedbackServiceImpl extends ServiceImpl<FeedbackMapper, Feedback> implements IFeedbackService {

    @Autowired
    private FeedbackMapper feedbackMapper;
    @Autowired
    private UserMapper userMapper;

    /**
     * 分页查询反馈信息
     *
     * @param feedbackDTO 反馈信息查询条件
     * @return 反馈信息分页结果
     */
    @Override
    @Cacheable(key = "'getFeedbackList' + #feedbackDTO.pageNum + '-' + #feedbackDTO.pageSize + '-' + #feedbackDTO.keyword + '-' + #feedbackDTO.status")
    public Result<PageResult<Feedback>> getAllFeedbacks(FeedbackDTO feedbackDTO) {
        // 分页查询
        Page<Feedback> page = new Page<>(feedbackDTO.getPageNum(), feedbackDTO.getPageSize());
        QueryWrapper<Feedback> queryWrapper = new QueryWrapper<>();
        if (feedbackDTO.getKeyword() != null) {
            queryWrapper.like("feedback", feedbackDTO.getKeyword());
        }
        if (feedbackDTO.getStatus() != null) {
            queryWrapper.eq("status", feedbackDTO.getStatus());
        }
        queryWrapper.orderByAsc("status").orderByDesc("create_time");

        IPage<Feedback> feedbackPage = feedbackMapper.selectPage(page, queryWrapper);
        if (feedbackPage.getRecords().size() == 0) {
            return Result.success(MessageConstant.DATA_NOT_FOUND, new PageResult<>(0L, List.of()));
        }

        List<Long> userIds = feedbackPage.getRecords().stream()
                .map(Feedback::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, String> usernames = userIds.isEmpty()
                ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(User::getUserId, User::getUsername));
        feedbackPage.getRecords().forEach(feedback ->
                feedback.setUsername(usernames.get(feedback.getUserId())));

        return Result.success(new PageResult<>(feedbackPage.getTotal(), feedbackPage.getRecords()));
    }

    @Override
    public Result<PageResult<Feedback>> getMyFeedbacks(FeedbackDTO feedbackDTO) {
        Map<String, Object> claims = ThreadLocalUtil.get();
        Long userId = TypeConversionUtil.toLong(claims.get(JwtClaimsConstant.USER_ID));
        Page<Feedback> page = new Page<>(feedbackDTO.getPageNum(), feedbackDTO.getPageSize());
        QueryWrapper<Feedback> queryWrapper = new QueryWrapper<Feedback>()
                .eq("user_id", userId)
                .orderByDesc("create_time");

        if (feedbackDTO.getKeyword() != null && !feedbackDTO.getKeyword().isBlank()) {
            queryWrapper.like("feedback", feedbackDTO.getKeyword().trim());
        }

        IPage<Feedback> feedbackPage = feedbackMapper.selectPage(page, queryWrapper);
        User user = userMapper.selectById(userId);
        String username = user == null ? null : user.getUsername();
        feedbackPage.getRecords().forEach(feedback -> feedback.setUsername(username));
        return Result.success(new PageResult<>(feedbackPage.getTotal(), feedbackPage.getRecords()));
    }

    @Override
    @CacheEvict(cacheNames = "feedbackCache", allEntries = true)
    public Result handleFeedback(Long feedbackId, FeedbackHandleDTO feedbackHandleDTO) {
        Feedback feedback = feedbackMapper.selectById(feedbackId);
        if (feedback == null) {
            return Result.error(MessageConstant.DATA_NOT_FOUND);
        }

        Integer status = feedbackHandleDTO.getStatus();
        if (status == null || status < FeedbackStatusEnum.PENDING.getId()
                || status > FeedbackStatusEnum.RESOLVED.getId()) {
            return Result.error("反馈状态无效");
        }

        String adminReply = feedbackHandleDTO.getAdminReply();
        adminReply = adminReply == null || adminReply.isBlank() ? null : adminReply.trim();
        if (Objects.equals(status, FeedbackStatusEnum.RESOLVED.getId()) && adminReply == null) {
            return Result.error("标记为已处理时请填写回复内容");
        }

        Map<String, Object> claims = ThreadLocalUtil.get();
        Long adminId = claims == null
                ? null
                : TypeConversionUtil.toLong(claims.get(JwtClaimsConstant.ADMIN_ID));
        if (adminId == null) {
            return Result.error(MessageConstant.NO_PERMISSION);
        }

        boolean pending = Objects.equals(status, FeedbackStatusEnum.PENDING.getId());
        feedbackMapper.updateHandling(
                feedbackId,
                status,
                pending ? null : adminReply,
                pending ? null : adminId,
                pending ? null : LocalDateTime.now());

        return Result.success("反馈处理结果已保存");
    }

    /**
     * 删除反馈信息
     *
     * @param feedbackId 反馈信息id
     * @return 反馈信息删除结果
     */
    @Override
    @CacheEvict(cacheNames = "feedbackCache", allEntries = true)
    public Result deleteFeedback(Long feedbackId) {
        if (feedbackMapper.deleteById(feedbackId) == 0) {
            return Result.error(MessageConstant.DELETE + MessageConstant.FAILED);
        }
        return Result.success(MessageConstant.DELETE + MessageConstant.SUCCESS);
    }

    /**
     * 批量删除反馈信息
     *
     * @param feedbackIds 反馈信息id列表
     * @return 反馈信息批量删除结果
     */
    @Override
    @CacheEvict(cacheNames = "feedbackCache", allEntries = true)
    public Result deleteFeedbacks(List<Long> feedbackIds) {
        if (feedbackMapper.deleteByIds(feedbackIds) == 0) {
            return Result.error(MessageConstant.DELETE + MessageConstant.FAILED);
        }
        return Result.success(MessageConstant.DELETE + MessageConstant.SUCCESS);
    }

    /**
     * 添加反馈信息
     *
     * @param content 反馈信息内容
     * @return 反馈信息添加结果
     */
    @Override
    @CacheEvict(cacheNames = "feedbackCache", allEntries = true)
    public Result addFeedback(String content) {
        if (content == null || content.trim().length() < 10 || content.trim().length() > 200) {
            return Result.error("反馈内容长度必须为 10 至 200 个字符");
        }

        Map<String, Object> map = ThreadLocalUtil.get();
        Object userIdObj = map.get(JwtClaimsConstant.USER_ID);
        Long userId = TypeConversionUtil.toLong(userIdObj);

        Feedback feedback = new Feedback();
        feedback.setUserId(userId)
                .setFeedback(content.trim())
                .setCreateTime(LocalDateTime.now())
                .setStatus(FeedbackStatusEnum.PENDING.getId());

        if (feedbackMapper.insert(feedback) == 0) {
            return Result.error(MessageConstant.ADD + MessageConstant.FAILED);
        }
        return Result.success(MessageConstant.ADD + MessageConstant.SUCCESS);
    }

}
