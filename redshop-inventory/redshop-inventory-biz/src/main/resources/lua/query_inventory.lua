-- KEYS[1] = inventory:{skuId}:bucket
-- ARGV[1] = totalBuckets   总桶数

local baseKey = KEYS[1]
local buckets = tonumber(ARGV[1])

local keys = {}
for i = 1, buckets do
    keys[i] = baseKey .. ":" .. i
end

local unpack = unpack or table.unpack
local vals = redis.call("MGET", unpack(keys))

local sum = 0
for i = 1, buckets do
    local n = tonumber(vals[i]) or 0
    sum = sum + n
end

return sum