package com.cloudlecture.platform.service;

import com.cloudlecture.platform.entity.ChatMessage;
import com.cloudlecture.platform.entity.Friendship;
import com.cloudlecture.platform.repository.ChatMessageRepository;
import com.cloudlecture.platform.repository.FriendshipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class FriendshipService {

    private final FriendshipRepository friendshipRepository;
    private final ChatMessageRepository chatMessageRepository;

    public FriendshipService(FriendshipRepository friendshipRepository, ChatMessageRepository chatMessageRepository) {
        this.friendshipRepository = friendshipRepository;
        this.chatMessageRepository = chatMessageRepository;
    }

    @Transactional
    public Friendship sendFriendRequest(Long userId, Long friendId, String remark) {
        // Check if already friends
        Optional<Friendship> existing = friendshipRepository.findByUserIdAndFriendId(userId, friendId);
        if (existing.isPresent()) {
            Friendship existingFriendship = existing.get();
            // If already accepted, return existing (they are friends)
            if ("accepted".equals(existingFriendship.getStatus())) {
                return existingFriendship;
            }
            // If pending or rejected, update to pending (resend request)
            existingFriendship.setStatus("pending");
            existingFriendship.setRemark(remark);
            return friendshipRepository.save(existingFriendship);
        }

        // Also check reverse direction
        Optional<Friendship> reverse = friendshipRepository.findByUserIdAndFriendId(friendId, userId);
        if (reverse.isPresent()) {
            Friendship reverseFriendship = reverse.get();
            // If already accepted, return existing (they are friends)
            if ("accepted".equals(reverseFriendship.getStatus())) {
                return reverseFriendship;
            }
            // If pending or rejected, update to pending (resend request)
            reverseFriendship.setStatus("pending");
            reverseFriendship.setRemark(remark);
            return friendshipRepository.save(reverseFriendship);
        }

        Friendship friendship = new Friendship();
        friendship.setUserId(userId);
        friendship.setFriendId(friendId);
        friendship.setRemark(remark);
        friendship.setStatus("pending");
        return friendshipRepository.save(friendship);
    }

    @Transactional
    public Friendship acceptFriendRequest(Long requestId, Long userId) {
        Optional<Friendship> friendship = friendshipRepository.findById(requestId);
        if (friendship.isPresent() && friendship.get().getFriendId().equals(userId)) {
            friendship.get().setStatus("accepted");
            return friendshipRepository.save(friendship.get());
        }
        return null;
    }

    @Transactional
    public Friendship rejectFriendRequest(Long requestId, Long userId) {
        Optional<Friendship> friendship = friendshipRepository.findById(requestId);
        if (friendship.isPresent() && friendship.get().getFriendId().equals(userId)) {
            friendship.get().setStatus("rejected");
            return friendshipRepository.save(friendship.get());
        }
        return null;
    }

    public List<Friendship> getPendingRequests(Long userId) {
        return friendshipRepository.findByFriendIdAndStatus(userId, "pending");
    }

    public List<Friendship> getSentRequests(Long userId) {
        return friendshipRepository.findByUserIdAndStatus(userId, "pending");
    }

    public List<Long> getAcceptedFriendIds(Long userId) {
        return friendshipRepository.findFriendIdsByUserIdAndStatus(userId, "accepted");
    }

    public boolean areFriends(Long userId1, Long userId2) {
        return friendshipRepository.areFriends(userId1, userId2);
    }

    public List<Friendship> getAcceptedFriendships(Long userId) {
        return friendshipRepository.findAcceptedFriendships(userId);
    }

    @Transactional
    public void deleteFriendship(Long userId1, Long userId2) {
        System.out.println("=== FriendshipService.deleteFriendship ===");
        System.out.println("userId1: " + userId1 + ", userId2: " + userId2);

        // Delete chat messages between the two users
        List<ChatMessage> messages = chatMessageRepository.findConversationMessages(userId1, userId2);
        if (!messages.isEmpty()) {
            System.out.println("Deleting " + messages.size() + " chat messages between users");
            chatMessageRepository.deleteAll(messages);
        }

        // Delete friendship in both directions
        Optional<Friendship> friendship1 = friendshipRepository.findByUserIdAndFriendId(userId1, userId2);
        if (friendship1.isPresent()) {
            System.out.println("Deleting friendship (userId1 -> userId2)");
            friendshipRepository.delete(friendship1.get());
        }

        Optional<Friendship> friendship2 = friendshipRepository.findByUserIdAndFriendId(userId2, userId1);
        if (friendship2.isPresent()) {
            System.out.println("Deleting friendship (userId2 -> userId1)");
            friendshipRepository.delete(friendship2.get());
        }
    }
}
