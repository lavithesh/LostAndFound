package com.lostandfound.io.lostfound.service;

import java.time.Duration;

import java.util.List;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import com.lostandfound.io.lostfound.entity.user;

import lombok.RequiredArgsConstructor;


@Service
@RequiredArgsConstructor
public class RedisService{
	private static final String USER_DTO_KEY = "dto-";
	private static final String OTP_KEY = "otp-";

	private static final Duration USER_DTO_TTL = Duration.ofMinutes(15);
	private static final Duration OTP_TTL = Duration.ofMinutes(2);
	private static final Duration TICKET_TTL = Duration.ofMinutes(15);

    private final RedisTemplate<String, Object> redisTemplate;
    private final StringRedisTemplate stringRedisTemplate;

    private static final DefaultRedisScript<Long> ISSUE_RESET_CODE = new DefaultRedisScript<>("""
        if not redis.call('SET', KEYS[2], '1', 'NX', 'EX', 60) then return 0 end
        redis.call('HSET', KEYS[1], 'code', ARGV[1], 'attempts', 0)
        redis.call('EXPIRE', KEYS[1], 120)
        return 1
        """, Long.class);

    private static final DefaultRedisScript<Long> VERIFY_RESET_CODE = new DefaultRedisScript<>("""
        local code = redis.call('HGET', KEYS[1], 'code')
        if not code then return 0 end
        if code == ARGV[1] then
            redis.call('DEL', KEYS[1])
            return 1
        end
        if redis.call('HINCRBY', KEYS[1], 'attempts', 1) >= 5 then
            redis.call('DEL', KEYS[1])
            return -1
        end
        return -2
        """, Long.class);

    public boolean issueRegistrationCode(String email, int otp) {
        String prefix = "registration:{" + email + "}:";
        return Long.valueOf(1).equals(stringRedisTemplate.execute(ISSUE_RESET_CODE,
                List.of(prefix + "code", prefix + "cooldown"), Integer.toString(otp)));
    }

    public long consumeRegistrationCode(String email, int otp) {
        return stringRedisTemplate.execute(VERIFY_RESET_CODE,
                List.of("registration:{" + email + "}:code"), Integer.toString(otp));
    }

    public void clearRegistration(String email) {
        redisTemplate.delete(USER_DTO_KEY + email);
    }

    private String resetCodeKey(int userId) {
        return "password-reset:{" + userId + "}:code";
    }

    public boolean issueResetCode(int userId, int otp) {
        return Long.valueOf(1).equals(stringRedisTemplate.execute(ISSUE_RESET_CODE,
                List.of(resetCodeKey(userId), "password-reset:{" + userId + "}:cooldown"),
                Integer.toString(otp)));
    }

    public long verifyAndConsumeResetCode(int userId, int otp) {
        return stringRedisTemplate.execute(VERIFY_RESET_CODE, List.of(resetCodeKey(userId)),
                Integer.toString(otp));
    }

	
	public void saveUserDto(String email, user userDto) {
		redisTemplate.opsForValue().set(USER_DTO_KEY + email, userDto, USER_DTO_TTL);
	}

	
	public void saveOtp(String email, int otp) {
		redisTemplate.opsForValue().set(OTP_KEY + email, otp, OTP_TTL);
	}


	public user getUserDto(String email) {
		Object value = redisTemplate.opsForValue().get(USER_DTO_KEY + email);
		return (value instanceof user dto) ? dto : null;
	}

	
	public int getOtp(String email) {
		Object value = redisTemplate.opsForValue().get(OTP_KEY + email);
		return (value instanceof Integer otp) ? otp : 0;
	}
}
