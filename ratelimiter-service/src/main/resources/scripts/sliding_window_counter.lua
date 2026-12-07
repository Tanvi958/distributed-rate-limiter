-- KEYS[1] = current window counter key, KEYS[2] = previous window counter key
-- ARGV[1] = limit, ARGV[2] = window in ms, ARGV[3] = now in ms
local limit  = tonumber(ARGV[1])
local window = tonumber(ARGV[2])
local now    = tonumber(ARGV[3])

local elapsed = now % window
local weight  = (window - elapsed) / window

local prev = tonumber(redis.call('GET', KEYS[2]) or '0')
local curr = tonumber(redis.call('GET', KEYS[1]) or '0')

local estimated = prev * weight + curr
if estimated >= limit then
  return 0
end

redis.call('INCR', KEYS[1])
redis.call('PEXPIRE', KEYS[1], window * 2)
return 1
