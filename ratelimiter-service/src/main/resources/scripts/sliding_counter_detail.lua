-- KEYS[1] = key prefix; ARGV[1] = limit, ARGV[2] = window in ms
-- time comes from Redis; returns {allowed, remaining, retry_after_ms}
local limit  = tonumber(ARGV[1])
local window = tonumber(ARGV[2])

local t   = redis.call('TIME')
local now = tonumber(t[1]) * 1000 + math.floor(tonumber(t[2]) / 1000)

local idx     = math.floor(now / window)
local curKey  = KEYS[1] .. ':' .. idx
local prevKey = KEYS[1] .. ':' .. (idx - 1)

local elapsed = now % window
local weight  = (window - elapsed) / window

local prev = tonumber(redis.call('GET', prevKey) or '0')
local curr = tonumber(redis.call('GET', curKey) or '0')

local estimated = prev * weight + curr
if estimated >= limit then
  return {0, 0, window - elapsed}
end

redis.call('INCR', curKey)
redis.call('PEXPIRE', curKey, window * 2)
return {1, math.max(0, math.floor(limit - estimated - 1)), 0}
