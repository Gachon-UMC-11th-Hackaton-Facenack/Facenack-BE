package org.example.facenack.global.storage;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class S3ImageStorageTest {

    private final S3Client s3 = mock(S3Client.class);
    private final S3ImageStorage storage = new S3ImageStorage(s3, "faceknack-images", "ap-northeast-2");

    @Test
    void uploadsAndReturnsPublicUrl() throws IOException {
        String url = storage.saveJpeg(new byte[]{1, 2, 3}, "generations");

        ArgumentCaptor<PutObjectRequest> req = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3).putObject(req.capture(), any(RequestBody.class));
        assertThat(req.getValue().bucket()).isEqualTo("faceknack-images");
        assertThat(req.getValue().key()).matches("generations/[0-9a-f-]{36}\\.jpg");
        assertThat(req.getValue().contentType()).isEqualTo("image/jpeg");
        assertThat(url).isEqualTo("https://faceknack-images.s3.ap-northeast-2.amazonaws.com/" + req.getValue().key());
    }

    @Test
    void wrapsS3ErrorInIoException() {
        when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(SdkClientException.create("network"));

        assertThatThrownBy(() -> storage.saveJpeg(new byte[]{1}, "generations"))
                .isInstanceOf(IOException.class);
    }

    @Test
    void convertsDbPathToS3PublicUrl() {
        assertThat(storage.urlOf("/snacks/ace.jpg"))
                .isEqualTo("https://faceknack-images.s3.ap-northeast-2.amazonaws.com/snacks/ace.jpg");
    }

    @Test
    void readsSeedImageFromS3OnceAndCachesIt() throws IOException {
        when(s3.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenReturn(ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), new byte[]{7}));

        assertThat(storage.read("/snacks/ace.jpg")).containsExactly(7);
        assertThat(storage.read("/snacks/ace.jpg")).containsExactly(7);

        ArgumentCaptor<GetObjectRequest> req = ArgumentCaptor.forClass(GetObjectRequest.class);
        verify(s3, times(1)).getObjectAsBytes(req.capture());
        assertThat(req.getValue().key()).isEqualTo("snacks/ace.jpg");
    }

    @Test
    void rejectsPathEscapingToParentFolder() {
        assertThatThrownBy(() -> storage.urlOf("/snacks/../../etc/passwd"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsInvalidFolder() {
        assertThatThrownBy(() -> storage.saveJpeg(new byte[]{1}, "../etc"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> storage.saveJpeg(new byte[]{1}, "/generations"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
