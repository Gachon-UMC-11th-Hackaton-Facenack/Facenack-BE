package org.example.facenack.domain.post.service;

import lombok.RequiredArgsConstructor;
import org.example.facenack.domain.post.dto.MyPostsResponse;
import org.example.facenack.domain.post.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MyPostService {

    private final PostRepository postRepository;

    public MyPostsResponse getMyPosts(Long memberId) {
        List<MyPostsResponse.MyPostResponse> content = postRepository.findMyPublicPosts(memberId).stream()
                .map(post -> new MyPostsResponse.MyPostResponse(
                        post.getPostId(),
                        new MyPostsResponse.SnackResponse(post.getSnackId(), post.getSnackName()),
                        post.getResultImageUrl(),
                        post.getLikeCount(),
                        post.getCommentCount(),
                        post.getCreatedAt()
                ))
                .toList();
        return new MyPostsResponse(content, content.size());
    }
}
