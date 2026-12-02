package edu.institution.ims.security;

import edu.institution.ims.user.UserRepository;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CustomUserDetailsService implements UserDetailsService {
    private static final long CACHE_TTL_MS = 15_000L;
    private record CachedPrincipal(UserPrincipal principal, long expiresAtMs) {}
    private final UserRepository users;
    private final ConcurrentHashMap<Long, CachedPrincipal> byIdCache = new ConcurrentHashMap<>();
    public CustomUserDetailsService(UserRepository users) { this.users = users; }
    @Override public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return users.findByEmailIgnoreCase(email).map(UserPrincipal::from).orElseThrow(() -> new UsernameNotFoundException("Account not found"));
    }
    public UserPrincipal loadById(Long id) {
        long now = System.currentTimeMillis();
        CachedPrincipal cached = byIdCache.get(id);
        if (cached != null && cached.expiresAtMs() > now) {
            return cached.principal();
        }
        UserPrincipal loaded = users.findById(id).map(UserPrincipal::from).orElseThrow(() -> new UsernameNotFoundException("Account not found"));
        byIdCache.put(id, new CachedPrincipal(loaded, now + CACHE_TTL_MS));
        return loaded;
    }
    public void evict(Long id) { if (id != null) byIdCache.remove(id); }
    public void evictAll() { byIdCache.clear(); }
}

