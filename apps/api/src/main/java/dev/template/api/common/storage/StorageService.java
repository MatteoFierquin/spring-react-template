package dev.template.api.common.storage;

import dev.template.api.common.config.StorageProperties;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/** Thin S3 facade: presigned URLs (clients talk to S3 directly) and server-side operations. */
@Service
public class StorageService {

    /** What the client needs to upload directly: PUT {@code url} with {@code headers}. */
    public record PresignedUpload(String url, Map<String, String> headers, Instant expiresAt) {}

    public record ObjectInfo(long size, String contentType) {}

    private final S3Client s3;
    private final S3Presigner presigner;
    private final StorageProperties props;
    private final Clock clock;

    public StorageService(S3Client s3, S3Presigner presigner, StorageProperties props, Clock clock) {
        this.s3 = s3;
        this.presigner = presigner;
        this.props = props;
        this.clock = clock;
    }

    /** Content-Type and Content-Length are signed: the upload must match them exactly. */
    public PresignedUpload presignPut(String key, String contentType, long contentLength, Duration ttl) {
        Duration effective = ttl != null ? ttl : props.uploadUrlTtl();
        var presigned = presigner.presignPutObject(r -> r.signatureDuration(effective)
                .putObjectRequest(p -> p.bucket(props.bucket())
                        .key(key)
                        .contentType(contentType)
                        .contentLength(contentLength)));
        return new PresignedUpload(
                presigned.url().toString(),
                Map.of("Content-Type", contentType),
                clock.instant().plus(effective));
    }

    public String presignGet(String key, Duration ttl, String downloadFileName) {
        Duration effective = ttl != null ? ttl : props.downloadUrlTtl();
        return presigner
                .presignGetObject(r -> r.signatureDuration(effective).getObjectRequest(g -> {
                    g.bucket(props.bucket()).key(key);
                    if (downloadFileName != null) {
                        g.responseContentDisposition("attachment; filename*=UTF-8''"
                                + URLEncoder.encode(downloadFileName, StandardCharsets.UTF_8)
                                        .replace("+", "%20"));
                    }
                }))
                .url()
                .toString();
    }

    public Optional<ObjectInfo> head(String key) {
        try {
            HeadObjectResponse head =
                    s3.headObject(r -> r.bucket(props.bucket()).key(key));
            return Optional.of(new ObjectInfo(head.contentLength(), head.contentType()));
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        } catch (S3Exception e) {
            if (e.statusCode() == 404) return Optional.empty();
            throw e;
        }
    }

    public void put(String key, byte[] bytes, String contentType) {
        s3.putObject(r -> r.bucket(props.bucket()).key(key).contentType(contentType), RequestBody.fromBytes(bytes));
    }

    public void delete(String key) {
        s3.deleteObject(r -> r.bucket(props.bucket()).key(key));
    }

    public void deleteAll(Collection<String> keys) {
        List<ObjectIdentifier> ids = keys.stream()
                .map(k -> ObjectIdentifier.builder().key(k).build())
                .toList();
        for (int i = 0; i < ids.size(); i += 1000) {
            List<ObjectIdentifier> batch = ids.subList(i, Math.min(ids.size(), i + 1000));
            s3.deleteObjects(r -> r.bucket(props.bucket())
                    .delete(Delete.builder().objects(batch).quiet(true).build()));
        }
    }
}
