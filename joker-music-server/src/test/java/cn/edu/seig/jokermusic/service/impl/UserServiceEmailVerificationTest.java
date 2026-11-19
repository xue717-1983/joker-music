package cn.edu.seig.jokermusic.service.impl;

import cn.edu.seig.jokermusic.enumeration.EmailCodePurpose;
import cn.edu.seig.jokermusic.mapper.UserMapper;
import cn.edu.seig.jokermusic.model.dto.UserRegisterDTO;
import cn.edu.seig.jokermusic.model.dto.UserResetPasswordDTO;
import cn.edu.seig.jokermusic.model.entity.User;
import cn.edu.seig.jokermusic.result.Result;
import cn.edu.seig.jokermusic.service.EmailService;
import cn.edu.seig.jokermusic.service.MinioService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceEmailVerificationTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private StringRedisTemplate stringRedisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;
    @Mock
    private EmailService emailService;
    @Mock
    private MinioService minioService;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void sendingCodeStoresItUnderPurposeSpecificKey() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(userMapper.selectOne(any())).thenReturn(null);
        when(valueOperations.setIfAbsent(anyString(), eq("1"), eq(60L), eq(TimeUnit.SECONDS))).thenReturn(true);
        when(emailService.sendVerificationCodeEmail("user@example.com", EmailCodePurpose.REGISTER))
                .thenReturn("A1B2C3");

        Result result = userService.sendVerificationCode("User@Example.com", EmailCodePurpose.REGISTER);

        assertEquals(0, result.getCode());
        verify(valueOperations).set("verificationCode:register:user@example.com", "A1B2C3", 5, TimeUnit.MINUTES);
        verify(emailService).sendVerificationCodeEmail("user@example.com", EmailCodePurpose.REGISTER);
    }

    @Test
    void repeatedCodeRequestIsRejectedBeforeSendingAnotherEmail() {
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(userMapper.selectOne(any())).thenReturn(null);
        when(valueOperations.setIfAbsent(anyString(), eq("1"), eq(60L), eq(TimeUnit.SECONDS))).thenReturn(false);

        Result result = userService.sendVerificationCode("user@example.com", EmailCodePurpose.REGISTER);

        assertEquals(1, result.getCode());
        verify(emailService, never()).sendVerificationCodeEmail(anyString(), any());
    }

    @Test
    void resetCodeRequestForUnknownEmailDoesNotRevealAccountExistence() {
        when(userMapper.selectOne(any())).thenReturn(null);

        Result result = userService.sendVerificationCode("unknown@example.com", EmailCodePurpose.RESET_PASSWORD);

        assertEquals(0, result.getCode());
        verify(stringRedisTemplate, never()).opsForValue();
        verify(emailService, never()).sendVerificationCodeEmail(anyString(), any());
    }

    @Test
    void invalidRegistrationCodeDoesNotCreateAnAccount() {
        when(userMapper.selectOne(any())).thenReturn(null);
        when(stringRedisTemplate.execute(any(RedisScript.class), anyList(), eq("A1B2C3"))).thenReturn(0L);
        UserRegisterDTO request = new UserRegisterDTO();
        request.setUsername("tester");
        request.setEmail("user@example.com");
        request.setPassword("Password1");
        request.setVerificationCode("A1B2C3");

        Result result = userService.register(request);

        assertEquals(1, result.getCode());
        verify(stringRedisTemplate).execute(any(RedisScript.class),
                eq(List.of("verificationCode:register:user@example.com")), eq("A1B2C3"));
        verify(userMapper, never()).insert(any(User.class));
    }

    @Test
    void registrationConsumesRegisterCodeAndStoresNormalizedEmail() {
        when(userMapper.selectOne(any())).thenReturn(null);
        when(stringRedisTemplate.execute(any(RedisScript.class), anyList(), eq("A1B2C3"))).thenReturn(1L);
        when(userMapper.insert(any(User.class))).thenReturn(1);
        UserRegisterDTO request = new UserRegisterDTO();
        request.setUsername("tester");
        request.setEmail("User@Example.com");
        request.setPassword("Password1");
        request.setVerificationCode("A1B2C3");

        Result result = userService.register(request);

        assertEquals(0, result.getCode());
        verify(stringRedisTemplate).execute(any(RedisScript.class),
                eq(List.of("verificationCode:register:user@example.com")), eq("A1B2C3"));
        ArgumentCaptor<User> insertedUser = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(insertedUser.capture());
        assertEquals("user@example.com", insertedUser.getValue().getEmail());
    }

    @Test
    void passwordResetConsumesOnlyResetPurposeCode() {
        when(userMapper.selectOne(any())).thenReturn(new User().setUserId(23L));
        when(stringRedisTemplate.execute(any(RedisScript.class), anyList(), eq("A1B2C3"))).thenReturn(1L);
        when(userMapper.update(any(), any())).thenReturn(1);
        UserResetPasswordDTO request = new UserResetPasswordDTO();
        request.setEmail("USER@example.com");
        request.setVerificationCode("A1B2C3");
        request.setNewPassword("Password2");
        request.setRepeatPassword("Password2");

        Result result = userService.resetUserPassword(request);

        assertEquals(0, result.getCode());
        verify(stringRedisTemplate).execute(any(RedisScript.class),
                eq(List.of("verificationCode:reset-password:user@example.com")), eq("A1B2C3"));
        verify(userMapper).update(any(), any());
    }
}
