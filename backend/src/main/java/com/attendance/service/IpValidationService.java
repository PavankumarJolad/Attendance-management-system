package com.attendance.service;

import com.attendance.model.OfficeIpConfig;
import com.attendance.repository.OfficeIpConfigRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * IP Validation Service
 *
 * ONLY accepts real public IPs stored in the office_ip_config table.
 * System/router/LAN IPs (192.168.x.x, 10.x.x.x, 172.16.x.x, 127.0.0.1, ::1)
 * are explicitly REJECTED — even if they appear in the header chain.
 *
 * The frontend fetches the real public IP via ipify.org and sends it as
 * X-Real-Public-IP header. The backend trusts ONLY this header for IP check.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class IpValidationService {

    private final OfficeIpConfigRepository ipConfigRepo;

    /**
     * Extract the real public IP sent by the frontend via X-Real-Public-IP header.
     * This is the IP fetched by the React app from ipify.org — always a real public IP.
     * Falls back to X-Forwarded-For and then remoteAddr only as a last resort,
     * but those will still be validated against the allowlist.
     */
    public String getClientPublicIp(HttpServletRequest request) {
        // Primary: frontend-fetched real public IP (fetched via ipify.org on the client)
        String realPublicIp = request.getHeader("X-Real-Public-IP");
        if (realPublicIp != null && !realPublicIp.isBlank()) {
            String ip = realPublicIp.trim();
            log.debug("IP from X-Real-Public-IP header: {}", ip);
            return ip;
        }

        // Secondary: proxy/load balancer header
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            String ip = xForwardedFor.split(",")[0].trim();
            log.debug("IP from X-Forwarded-For header: {}", ip);
            return ip;
        }

        // Fallback: socket remote address
        String remoteAddr = request.getRemoteAddr();
        // Normalize IPv6 localhost
        if ("0:0:0:0:0:0:0:1".equals(remoteAddr) || "::1".equals(remoteAddr)) {
            remoteAddr = "127.0.0.1";
        }
        log.debug("IP from remoteAddr: {}", remoteAddr);
        return remoteAddr;
    }

    /**
     * Check if the given IP is a private/system/LAN IP.
     * These are NEVER allowed for office attendance regardless of DB config.
     * Router IPs (192.168.x.x, 10.x.x.x, 172.16-31.x.x), loopback (127.x.x.x),
     * and link-local (169.254.x.x) are all considered system IPs.
     */
    public boolean isSystemOrPrivateIp(String ip) {
        if (ip == null || ip.isBlank()) return true;
        return ip.startsWith("192.168.")
            || ip.startsWith("10.")
            || ip.startsWith("127.")
            || ip.startsWith("169.254.")
            || ip.equals("::1")
            || ip.equals("0:0:0:0:0:0:0:1")
            || isRfc1918Range172(ip);
    }

    private boolean isRfc1918Range172(String ip) {
        // 172.16.0.0 – 172.31.255.255
        if (!ip.startsWith("172.")) return false;
        try {
            int second = Integer.parseInt(ip.split("\\.")[1]);
            return second >= 16 && second <= 31;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Main validation method.
     * Returns true ONLY if:
     *   1. IP is NOT a system/private IP
     *   2. IP exists in office_ip_config table with active=true
     */
    public boolean isAllowedOfficeIp(String ip) {
        if (isSystemOrPrivateIp(ip)) {
            log.warn("Rejected system/private IP for office attendance: {}", ip);
            return false;
        }
        List<OfficeIpConfig> activeIps = ipConfigRepo.findByActiveTrue();
        for (OfficeIpConfig config : activeIps) {
            if (config.getIpAddress().trim().equals(ip.trim())) {
                log.info("IP allowed: {} matched config '{}'", ip, config.getLabel());
                return true;
            }
        }
        log.warn("IP not in allowlist: {}", ip);
        return false;
    }
}
