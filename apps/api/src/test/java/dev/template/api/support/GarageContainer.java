package dev.template.api.support;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

/**
 * Single-node Garage, configured like docker-compose.dev-services.yml (same garage.toml) and bootstrapped
 * through its admin API, like docker/garage/init.sh.
 */
public class GarageContainer extends GenericContainer<GarageContainer> {

    public static final String BUCKET = "test";
    public static final String ACCESS_KEY = "GK000000000000000000000001";
    public static final String SECRET_KEY = "0000000000000000000000000000000000000000000000000000000000000001";
    private static final String ADMIN_TOKEN = "dev-admin-token";

    public GarageContainer() {
        super(DockerImageName.parse("docker.io/dxflrs/garage:v2.6.0"));
        withCopyFileToContainer(
                MountableFile.forHostPath(
                        Path.of("../../docker/garage/garage.toml").toAbsolutePath()),
                "/etc/garage.toml");
        withExposedPorts(3900, 3903);
        waitingFor(Wait.forHttp("/v2/GetClusterStatus")
                .forPort(3903)
                .withHeader("Authorization", "Bearer " + ADMIN_TOKEN));
    }

    public String s3Endpoint() {
        return "http://" + getHost() + ":" + getMappedPort(3900);
    }

    @Override
    public void start() {
        super.start();
        try {
            bootstrap();
        } catch (Exception e) {
            throw new IllegalStateException("Garage bootstrap failed", e);
        }
    }

    private void bootstrap() throws Exception {
        String nodeId = field(admin("GET", "/v2/GetClusterStatus", null), "id");
        admin(
                "POST",
                "/v2/UpdateClusterLayout",
                "{\"roles\":[{\"id\":\"" + nodeId + "\",\"zone\":\"dc1\",\"capacity\":1000000000,\"tags\":[]}]}");
        admin("POST", "/v2/ApplyClusterLayout", "{\"version\":1}");
        String bucketId = field(admin("POST", "/v2/CreateBucket", "{\"globalAlias\":\"" + BUCKET + "\"}"), "id");
        admin(
                "POST",
                "/v2/ImportKey",
                "{\"accessKeyId\":\"" + ACCESS_KEY + "\",\"secretAccessKey\":\"" + SECRET_KEY
                        + "\",\"name\":\"test\"}");
        admin(
                "POST",
                "/v2/AllowBucketKey",
                "{\"bucketId\":\"" + bucketId + "\",\"accessKeyId\":\"" + ACCESS_KEY
                        + "\",\"permissions\":{\"read\":true,\"write\":true,\"owner\":true}}");
    }

    private String admin(String method, String path, String body) throws Exception {
        URI uri = URI.create("http://" + getHost() + ":" + getMappedPort(3903) + path);
        HttpRequest.Builder request = HttpRequest.newBuilder(uri).header("Authorization", "Bearer " + ADMIN_TOKEN);
        request = body == null
                ? request.GET()
                : request.header("Content-Type", "application/json")
                        .method(method, HttpRequest.BodyPublishers.ofString(body));
        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                throw new IllegalStateException(path + " → " + response.statusCode() + " " + response.body());
            }
            return response.body();
        }
    }

    private static String field(String json, String name) {
        Matcher m = Pattern.compile("\"" + name + "\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
        if (!m.find()) throw new IllegalStateException("No " + name + " in " + json);
        return m.group(1);
    }
}
