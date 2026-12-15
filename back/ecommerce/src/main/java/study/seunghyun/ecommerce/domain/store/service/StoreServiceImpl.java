package study.seunghyun.ecommerce.domain.store.service;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import study.seunghyun.ecommerce.domain.member.domain.Member;
import study.seunghyun.ecommerce.domain.member.repository.MemberRepository;
import study.seunghyun.ecommerce.domain.order.repository.OrderRepository;
import study.seunghyun.ecommerce.domain.search.event.StoresDeactivatedEvent;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.domain.store.domain.StoreStatus;
import study.seunghyun.ecommerce.domain.store.dto.StoreCreateRequest;
import study.seunghyun.ecommerce.domain.store.dto.StoreResponse;
import study.seunghyun.ecommerce.domain.store.repository.StoreRepository;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;
import study.seunghyun.ecommerce.global.PageResponse;
import study.seunghyun.ecommerce.global.Paging;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class StoreServiceImpl implements StoreService {

    private final StoreRepository storeRepository;
    private final MemberRepository memberRepository;
    private final StoreAccess storeAccess;
    private final OrderRepository orderRepository;
    private final ApplicationEventPublisher eventPublisher;

    // SELLER 권한 검사는 SecurityConfig에서 처리. 여기서는 탈퇴 여부만 확인 (탈퇴 후에도 액세스 토큰은 만료 전까지 유효)
    @Override
    public StoreResponse create(String loginId, StoreCreateRequest request) {
        Member member = memberRepository.findByLoginId(loginId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        member.requireActive();
        Store store = Store.builder()
                .name(request.name())
                .member(member)
                .build();
        return StoreResponse.from(storeRepository.save(store));
    }

    // 비활성 상점은 배송 처리를 할 수 없으므로 배송완료 전 주문이 있으면 막음
    @Override
    public StoreResponse delete(String loginId, Long storeId) {
        Store store = storeAccess.requireActiveOwnedStore(loginId, storeId);
        if (orderRepository.existsPendingByStoreId(storeId)) {
            throw new BusinessException(ErrorCode.PENDING_ORDERS_EXIST);
        }
        store.deactivate();
        eventPublisher.publishEvent(new StoresDeactivatedEvent(List.of(storeId)));
        return StoreResponse.from(store);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StoreResponse> getActiveStores(Pageable pageable) {
        return PageResponse.from(storeRepository.findByStatus(StoreStatus.ACTIVE, Paging.latestFirst(pageable))
                .map(StoreResponse::from));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StoreResponse> getMyActiveStores(String loginId, Pageable pageable) {
        Member member = memberRepository.findByLoginId(loginId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        member.requireActive();
        return PageResponse.from(storeRepository.findByMemberIdAndStatus(member.getId(), StoreStatus.ACTIVE,
                Paging.latestFirst(pageable)).map(StoreResponse::from));
    }

    @Override
    public void deactivateAllOf(Long memberId) {
        if (orderRepository.existsPendingByStoreMemberId(memberId)) {
            throw new BusinessException(ErrorCode.PENDING_ORDERS_EXIST);
        }
        storeRepository.deactivateAllByMemberId(memberId);
        eventPublisher.publishEvent(new StoresDeactivatedEvent(storeRepository.findIdsByMemberId(memberId)));
    }
}
