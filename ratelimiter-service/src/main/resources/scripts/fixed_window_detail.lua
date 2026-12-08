-- KEYS[1] = counter key; ARGV[1] = limit, ARGV[2] = window in ms
-- returns {allowed, remaining, retry_after_ms}
local limit     = tonumber(ARGV[1])
local window_ms = tonumber(ARGV[2])

local current = redis.call('INCR', KEYS[1])
if current == 1 then
  redis.call('PEXPIRE', KEYS[1], window_ms)
end

if current > limit then
  local ttl = redis.call('PTTL', KEYS[1])
  if ttl < 0 then
    ttl = window_ms
  end
  return {0, 0, ttl}
end
return {1, limit - current, 0}
