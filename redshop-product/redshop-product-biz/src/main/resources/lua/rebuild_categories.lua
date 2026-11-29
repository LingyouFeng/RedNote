-- KEYS[1] = 分类 hash key
-- ARGV    = field1, value1, field2, value2 ...（parentId -> 分片 JSON）
-- 返回：重建后的 field 数量

redis.call('DEL', KEYS[1])
local argc = #ARGV
for i = 1, argc, 2 do
    redis.call('HSET', KEYS[1], ARGV[i], ARGV[i + 1])
end
return redis.call('HLEN', KEYS[1])
