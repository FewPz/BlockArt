package com.blockart.plugin.core;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.blockart.plugin.types.RenderRequest;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;

/** Small per-player cache to support undo and multi-step flows. */
public final class RenderCache {
	
	private final Cache<UUID, RenderRequest> cache;

	public RenderCache(long maxSize, long expireAfter, TimeUnit unit) {
		this.cache = CacheBuilder.newBuilder().maximumSize(maxSize).expireAfterWrite(expireAfter, unit).build();
	}

	public RenderRequest get(UUID id) {
		return cache.getIfPresent(id);
	}

	public void put(UUID id, RenderRequest req) {
		cache.put(id, req);
	}

	public void remove(UUID id) {
		cache.invalidate(id);
	}
	
}
