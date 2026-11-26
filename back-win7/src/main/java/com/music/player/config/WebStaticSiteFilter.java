package com.music.player.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UriUtils;

import javax.servlet.FilterChain;
import javax.servlet.ServletContext;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 静态站点过滤器：将 web 目录下的各站点按目录名映射到根路径。
 *
 * <p>web 目录位于 jar 所在目录，例如：
 * <pre>
 * web/
 *   index.html
 *   front/
 *     index.html
 * </pre>
 * 访问 http://127.0.0.1:8080/ 优先返回 web/index.html，
 * 访问 http://127.0.0.1:8080/index.html 返回 web/index.html，
 * 访问 http://127.0.0.1:8080/front 返回 web/front/index.html，
 * 访问 http://127.0.0.1:8080/front/css/app.css 返回 web/front/css/app.css。</p>
 *
 * <p>web 目录及其文件优先级高于后端接口，过滤器优先级高于 Spring Security，静态站点无需登录即可访问。</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class WebStaticSiteFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(WebStaticSiteFilter.class);

    /** 与后端接口冲突的路径前缀，不参与静态站点匹配 */
    private static final Set<String> RESERVED_PREFIXES =
            new HashSet<>(Arrays.asList("api", "files", "error", "actuator"));

    private static final Pattern SITE_NAME_PATTERN = Pattern.compile("[A-Za-z0-9_-][A-Za-z0-9._-]*");

    private static final String INDEX_FILE = "index.html";

    private final Path webRoot;

    public WebStaticSiteFilter() {
        this.webRoot = resolveWebRoot();
        log.info("静态站点根目录：{}，访问 /<站点目录名> 即可打开", webRoot);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String method = request.getMethod();
        if (!"GET".equals(method) && !"HEAD".equals(method)) {
            filterChain.doFilter(request, response);
            return;
        }

        String path;
        try {
            path = resolvePath(request);
        } catch (IllegalArgumentException ex) {
            writeStatus(response, HttpServletResponse.SC_BAD_REQUEST, "请求路径不合法");
            return;
        }
        if (path == null) {
            filterChain.doFilter(request, response);
            return;
        }
        if (path.isEmpty()) {
            serveRootIndex(request, response, filterChain);
            return;
        }

        int slashIndex = path.indexOf('/');
        String siteName = slashIndex >= 0 ? path.substring(0, slashIndex) : path;
        boolean reserved = RESERVED_PREFIXES.contains(siteName.toLowerCase(Locale.ROOT));
        if (!reserved && SITE_NAME_PATTERN.matcher(siteName).matches()) {
            Path siteRoot = null;
            try {
                siteRoot = webRoot.resolve(siteName).normalize();
            } catch (InvalidPathException ignored) {
                // 非法路径，继续尝试 web 根目录文件
            }
            if (siteRoot != null && siteRoot.startsWith(webRoot) && Files.isDirectory(siteRoot)) {
                String relativePath = slashIndex >= 0 ? path.substring(slashIndex + 1) : "";
                try {
                    serveFile(request, response, siteRoot, relativePath);
                } catch (IOException ex) {
                    log.warn("静态站点文件读取失败，站点 {}，路径 {}", siteName, relativePath, ex);
                    if (!response.isCommitted()) {
                        writeStatus(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "静态文件读取失败");
                    }
                }
                return;
            }
        }

        if (reserved) {
            filterChain.doFilter(request, response);
            return;
        }

        // web 根目录下的文件优先级最高，例如 /index.html、/favicon.ico、/logo.png
        Path rootFile;
        try {
            rootFile = webRoot.resolve(path).normalize();
        } catch (InvalidPathException ex) {
            filterChain.doFilter(request, response);
            return;
        }
        if (rootFile.startsWith(webRoot) && Files.isRegularFile(rootFile)) {
            try {
                serveFile(request, response, webRoot, path);
            } catch (IOException ex) {
                log.warn("静态文件读取失败，路径 {}", path, ex);
                if (!response.isCommitted()) {
                    writeStatus(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "静态文件读取失败");
                }
            }
            return;
        }
        filterChain.doFilter(request, response);
    }

    /**
     * 解析请求路径并去除 context path，返回站点的相对路径（不含开头的 /）。
     * 根路径返回空字符串。
     */
    private String resolvePath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (StringUtils.hasLength(contextPath) && uri.startsWith(contextPath)) {
            uri = uri.substring(contextPath.length());
        }
        if (!uri.startsWith("/")) {
            return null;
        }
        if (uri.length() == 1) {
            return "";
        }
        return UriUtils.decode(uri.substring(1), StandardCharsets.UTF_8);
    }

    /**
     * 访问根路径时优先返回 web/index.html。
     */
    private void serveRootIndex(HttpServletRequest request, HttpServletResponse response,
                                FilterChain filterChain) throws ServletException, IOException {
        Path index = webRoot.resolve(INDEX_FILE).normalize();
        if (!index.startsWith(webRoot) || !Files.isRegularFile(index)) {
            filterChain.doFilter(request, response);
            return;
        }
        try {
            serveFile(request, response, webRoot, INDEX_FILE);
        } catch (IOException ex) {
            log.warn("web 根目录首页读取失败：{}", index, ex);
            if (!response.isCommitted()) {
                writeStatus(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "静态文件读取失败");
            }
        }
    }

    private void serveFile(HttpServletRequest request, HttpServletResponse response,
                           Path siteRoot, String relativePath) throws IOException {
        Path target;
        try {
            target = siteRoot.resolve(relativePath).normalize();
        } catch (InvalidPathException ex) {
            writeStatus(response, HttpServletResponse.SC_NOT_FOUND, "文件路径不合法");
            return;
        }
        if (!target.startsWith(siteRoot)) {
            writeStatus(response, HttpServletResponse.SC_NOT_FOUND, "文件路径不合法");
            return;
        }
        if (Files.isDirectory(target)) {
            target = target.resolve(INDEX_FILE).normalize();
        }
        if (!Files.isRegularFile(target)) {
            writeStatus(response, HttpServletResponse.SC_NOT_FOUND, "静态文件不存在");
            return;
        }

        long size = Files.size(target);
        String fileName = target.getFileName().toString();
        ServletContext servletContext = getServletContext();
        String contentType = servletContext != null ? servletContext.getMimeType(fileName) : null;
        if (contentType == null) {
            contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
        if (isTextContentType(contentType)) {
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        }
        response.setContentType(contentType);
        response.setContentLengthLong(size);
        response.setHeader("Cache-Control", "no-cache");

        if ("HEAD".equals(request.getMethod())) {
            return;
        }
        try (InputStream inputStream = Files.newInputStream(target)) {
            StreamUtils.copy(inputStream, response.getOutputStream());
        }
    }

    private boolean isTextContentType(String contentType) {
        return contentType.startsWith("text/")
                || contentType.contains("javascript")
                || contentType.contains("json")
                || contentType.contains("xml")
                || contentType.contains("svg");
    }

    private void writeStatus(HttpServletResponse response, int status, String message) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.reset();
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.TEXT_PLAIN_VALUE);
        response.getWriter().write(message);
    }

    /**
     * 运行 jar 时使用 jar 所在目录下的 web；开发环境（target/classes）使用项目根目录下的 web。
     */
    private Path resolveWebRoot() {
        try {
            URL location = WebStaticSiteFilter.class.getProtectionDomain().getCodeSource().getLocation();
            String url = location.toString();
            if (url.startsWith("jar:")) {
                // jar:file:/path/app.jar!/BOOT-INF/classes!/
                int end = url.indexOf("!/");
                String jarUrl = end > 0 ? url.substring(4, end) : url.substring(4);
                Path jarPath = Paths.get(URI.create(jarUrl));
                if (Files.isRegularFile(jarPath) && jarPath.getParent() != null) {
                    return jarPath.getParent().resolve("web").normalize();
                }
            } else if ("file".equals(location.getProtocol())) {
                Path codePath = Paths.get(location.toURI());
                if (Files.isRegularFile(codePath) && codePath.getParent() != null) {
                    return codePath.getParent().resolve("web").normalize();
                }
                if (Files.isDirectory(codePath)) {
                    if ("classes".equals(String.valueOf(codePath.getFileName()))
                            && codePath.getParent() != null && codePath.getParent().getParent() != null) {
                        return codePath.getParent().getParent().resolve("web").normalize();
                    }
                    return codePath.resolve("web").normalize();
                }
            }
        } catch (Exception ex) {
            log.warn("无法确定 jar 所在目录，使用当前工作目录下的 web", ex);
        }
        return Paths.get("web").toAbsolutePath().normalize();
    }
}
