package org.example.facenack.global.ai;

import lombok.extern.slf4j.Slf4j;
import org.example.facenack.global.storage.ImageStorage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 외부 AI(Google Gemini) 호출 담당. 과자 데이터는 호출하는 쪽(DB)에서 넘겨준다. */
@Slf4j
@Component
public class GeminiClient {

    private static final int INPUT_SIZE = 1024; // 보내기 전에 줄이는 크기

    /** AI에게 보여줄 과자 후보 */
    public record Candidate(Long snackId, String name, String matchRule) {}

    /**
     * 분석 결과. faceDetected가 false면 사진에 얼굴이 없다는 뜻.
     * rankings: 닮은 과자 3개 (닮은 순서). reasons: 1위 과자가 뽑힌 이유 3개.
     */
    public record Analysis(boolean faceDetected, List<Pick> rankings, List<Reason> reasons) {}

    public record Pick(Long snackId, int similarity) {}

    public record Reason(String title, String description) {}

    private static final int ANALYZE_SEED = 7;

    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper om = new ObjectMapper();
    private final String baseUrl;
    private final String apiKey;
    private final String matchModel;
    private final String imageModel;
    /** 스타일 참고용 완성 예시 이미지 경로 (실사 과자 + 얼굴). 로컬은 resources/static/ai/style-reference.png, 운영은 S3 ai/style-reference.png */
    static final String STYLE_REFERENCE_PATH = "/ai/style-reference.png";
    private final ImageStorage imageStorage;
    private volatile byte[] styleReference;

    public GeminiClient(
            @Value("${gemini.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
            @Value("${gemini.api-key:}") String apiKey,
            @Value("${gemini.match-model:gemini-3.1-flash-lite}") String matchModel,
            @Value("${gemini.image-model:gemini-nano-banana-3}") String imageModel,
            ImageStorage imageStorage) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.matchModel = matchModel;
        this.imageModel = imageModel;
        this.imageStorage = imageStorage;
    }

    /** 1단계: 사진과 과자별 판단 기준(match_rule)을 비교해 닮은 과자 3개와 1위 이유를 받는다. 같은 사진이면 같은 답이 나오게 무작위성을 끈다. */
    public Analysis analyze(byte[] photo, List<Candidate> candidates) throws IOException, InterruptedException {
        String list = candidates.stream()
                .map(c -> "- id " + c.snackId() + " / " + c.name() + ": " + c.matchRule())
                .collect(Collectors.joining("\n"));
        String prompt = """
                사진 속 사람의 얼굴을 아래 과자별 판단 기준과 하나하나 비교해서 가장 닮은 과자 3개를 골라줘.
                %s

                - rankings: 가장 닮은 과자 3개를 닮은 순서대로. snackId는 위 목록의 id만, 서로 다른 3개.
                  similarity는 닮은 정도(0~100 정수)이고 1위가 가장 높아야 해.
                - 판단 기준에 적힌 얼굴형, 이목구비, 표정 특징과 사진을 엄격하게 비교해. 특정 과자로 몰지 말고 기준에 가장 맞는 과자를 골라.
                - 특징이 뚜렷하지 않아 어느 과자와도 잘 맞지 않으면 꽝(질소)을 1위로 골라도 돼.
                - reasons: 1위 과자와 닮은 이유 3개. title은 얼굴 특징 짧게(예: 동그란 얼굴), description은 한 줄 설명.
                  외모를 깎아내리지 않는 유쾌한 한국어로 써.
                - 사진에 사람 얼굴이 없거나, 여러 명이거나, 너무 어두워서 알아볼 수 없으면 faceDetected를 false로 하고 rankings와 reasons는 빈 배열.
                """.formatted(list);

        JsonNode parts = send(matchModel, List.of(text(prompt), image(photo)), Map.of(
                "responseMimeType", "application/json",
                "responseSchema", analysisSchema(),
                "temperature", 0,
                "seed", ANALYZE_SEED));

        StringBuilder json = new StringBuilder();
        for (JsonNode part : parts) {
            if (!part.path("thought").asBoolean(false)) json.append(part.path("text").asString(""));
        }
        JsonNode root = om.readTree(json.toString());

        List<Pick> rankings = new ArrayList<>();
        for (JsonNode r : root.path("rankings")) {
            rankings.add(new Pick(r.path("snackId").asLong(), r.path("similarity").asInt()));
        }
        List<Reason> reasons = new ArrayList<>();
        for (JsonNode r : root.path("reasons")) {
            reasons.add(new Reason(r.path("title").asString(""), r.path("description").asString("")));
        }
        return new Analysis(root.path("faceDetected").asBoolean(false), rankings, reasons);
    }

    /**
     * 2단계: 사진 + 과자 사진(없으면 null) + 과자 프롬프트로, 사람 얼굴이 과자에 녹아든 실사 제품 사진 같은 이미지를 만든다.
     * seed가 같으면 비슷한 그림이 나온다.
     */
    public byte[] generate(byte[] photo, byte[] snackImage, String snackPrompt, int seed) throws IOException, InterruptedException {
        List<Object> input = new ArrayList<>();
        StringBuilder images = new StringBuilder("첫 번째 이미지는 사람 사진");
        input.add(image(photo));
        if (snackImage != null) {
            images.append(", ").append(ordinal(input.size())).append(" 이미지는 과자 사진");
            input.add(image(snackImage));
        }
        byte[] styleReference = styleReference();
        String exampleRule = "";
        if (styleReference != null) {
            String nth = ordinal(input.size());
            images.append(", ").append(nth).append(" 이미지는 완성 예시(스타일 참고용)");
            input.add(image(styleReference));
            exampleRule = "\n- " + nth + " 완성 예시에서는 사진 같은 질감, 조명, 얼굴이 과자에 녹아든 방식, 배경만 참고해."
                    + " 예시 속 과자 모양과 예시 속 사람 얼굴은 절대 따라 하지 마. 과자 모양은 과자 사진을, 얼굴은 첫 번째 사람 사진만 따라야 해.";
        }

        String prompt = images + "야.\n"
                + "실제 과자를 찍은 고해상도 제품 사진처럼, 이 사람의 얼굴이 과자 표면에 자연스럽게 녹아든 사실적인 이미지를 만들어줘."
                + exampleRule
                + "\n- 과자는 과자 사진의 모양, 색, 무늬, 질감(표면 결, 구멍, 부스러기, 광택)을 그대로 살린 진짜 과자처럼 보여야 해. 팔다리는 없이 과자 모양 그대로."
                + "\n- 얼굴은 과자에서 얼굴이 들어가기 자연스러운 면에 사진처럼 사실적으로 넣고, 피부는 과자 표면의 색과 질감으로 이어지게 해서 오려 붙인 티가 나지 않게 해줘."
                + " 머리카락은 과자의 위쪽 부분(초콜릿, 시즈닝, 껍질 등)으로 표현하거나 과자 위에 자연스럽게 얹어줘."
                + "\n- 가장 중요한 것: 친구가 보자마자 \"이거 걔다!\" 하고 알아볼 수 있어야 해. 사진 속 개인 특징을 정확히 옮겨줘."
                + "\n  · 머리: 길이, 가르마 방향, 앞머리 모양과 길이, 머리 색, 볼륨, 컬"
                + "\n  · 눈: 사진 속 눈 모양 그대로(쌍꺼풀 여부, 눈꼬리 방향, 눈 크기와 간격)"
                + "\n  · 눈썹: 굵기, 길이, 각도 / 코: 모양과 크기 / 입: 입술 두께와 입꼬리"
                + "\n  · 얼굴형: 턱선, 광대, 볼살 정도 / 피부 톤"
                + "\n  · 안경, 점, 귀걸이 같은 눈에 띄는 특징이 있으면 반드시 넣어줘"
                + "\n- 아래 과자별 요구사항에서는 표정과 분위기만 반영하고, 팔다리나 포즈 이야기는 무시해. 그 사람의 특징은 유지해줘."
                + "\n- 부드러운 스튜디오 조명, 과자 아래 옅은 그림자. 배경은 단색 연한 크림색."
                + " 과자별 요구사항에 글자가 없으면 글자와 로고는 넣지 마. 정사각형 이미지 한 장."
                + "\n\n과자별 요구사항: " + snackPrompt;
        input.add(0, text(prompt));

        for (JsonNode part : send(imageModel, input, Map.of("seed", seed))) {
            String base64 = part.at("/inlineData/data").asString("");
            if (!base64.isBlank() && !part.path("thought").asBoolean(false)) {
                return java.util.Base64.getDecoder().decode(base64);
            }
        }
        throw new IOException("응답에 이미지가 없음 (안전 정책으로 거절됐을 수 있음)");
    }

    private static String ordinal(int index) {
        return switch (index) {
            case 1 -> "두 번째";
            case 2 -> "세 번째";
            default -> (index + 1) + "번째";
        };
    }

    /** 스타일 참고 이미지. 처음 쓸 때 저장소에서 읽어 둔다. 못 읽으면 null(글 지시만으로 생성)이고 다음 호출에서 다시 시도한다. */
    private byte[] styleReference() {
        byte[] cached = styleReference;
        if (cached == null) {
            try {
                cached = imageStorage.read(STYLE_REFERENCE_PATH);
                styleReference = cached;
            } catch (IOException | RuntimeException e) {
                log.warn("스타일 참고 이미지 읽기 실패: {}", STYLE_REFERENCE_PATH, e);
            }
        }
        return cached;
    }

    private static Map<String, Object> analysisSchema() {
        Map<String, Object> pick = Map.of("type", "OBJECT",
                "properties", Map.of(
                        "snackId", Map.of("type", "INTEGER"),
                        "similarity", Map.of("type", "INTEGER")),
                "required", List.of("snackId", "similarity"));
        Map<String, Object> reason = Map.of("type", "OBJECT",
                "properties", Map.of(
                        "title", Map.of("type", "STRING"),
                        "description", Map.of("type", "STRING")),
                "required", List.of("title", "description"));
        return Map.of("type", "OBJECT",
                "properties", Map.of(
                        "faceDetected", Map.of("type", "BOOLEAN"),
                        "rankings", Map.of("type", "ARRAY", "items", pick, "maxItems", 3),
                        "reasons", Map.of("type", "ARRAY", "items", reason, "maxItems", 3)),
                "required", List.of("faceDetected", "rankings", "reasons"));
    }

    /** Gemini를 호출하고 응답의 parts를 돌려준다. 일시적인 오류(429, 5xx)는 한 번 재시도한다. */
    private JsonNode send(String model, List<Object> parts, Map<String, Object> generationConfig)
            throws IOException, InterruptedException {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IOException("GEMINI_API_KEY 환경변수가 설정되지 않음");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("contents", List.of(Map.of("role", "user", "parts", parts)));
        if (generationConfig != null) body.put("generationConfig", generationConfig);

        HttpRequest req = HttpRequest.newBuilder(URI.create(baseUrl + "/models/" + model + ":generateContent"))
                .timeout(Duration.ofSeconds(90))
                .header("x-goog-api-key", apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(om.writeValueAsString(body))).build();

        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() == 429 || res.statusCode() >= 500) {
            Thread.sleep(1500);
            res = http.send(req, HttpResponse.BodyHandlers.ofString());
        }
        if (res.statusCode() >= 300) {
            throw new IOException("Gemini 호출 실패 " + res.statusCode() + ": " + res.body());
        }
        return om.readTree(res.body()).at("/candidates/0/content/parts");
    }

    private static Map<String, Object> text(String text) {
        return Map.of("text", text);
    }

    private static Map<String, Object> image(byte[] bytes) throws IOException {
        return Map.of("inlineData", Map.of(
                "mimeType", "image/jpeg",
                "data", java.util.Base64.getEncoder().encodeToString(toSquareJpeg(bytes))));
    }

    /** 폰 사진의 회전 정보대로 바로 세운 뒤, 가운데를 정사각형으로 자르고 1024x1024 JPEG로 줄인다. */
    static byte[] toSquareJpeg(byte[] bytes) throws IOException {
        BufferedImage read = ImageIO.read(new ByteArrayInputStream(bytes));
        if (read == null) throw new IOException("읽을 수 없는 이미지 (JPEG, PNG만 가능)");
        BufferedImage src = ImageOrientation.apply(read, ImageOrientation.read(bytes));
        int side = Math.min(src.getWidth(), src.getHeight());
        int x = (src.getWidth() - side) / 2, y = (src.getHeight() - side) / 2;
        BufferedImage dst = new BufferedImage(INPUT_SIZE, INPUT_SIZE, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(src, 0, 0, INPUT_SIZE, INPUT_SIZE, x, y, x + side, y + side, Color.WHITE, null);
        g.dispose();
        var out = new ByteArrayOutputStream();
        ImageIO.write(dst, "jpg", out);
        return out.toByteArray();
    }
}
