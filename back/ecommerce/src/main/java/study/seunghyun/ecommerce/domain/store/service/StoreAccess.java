package study.seunghyun.ecommerce.domain.store.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import study.seunghyun.ecommerce.domain.store.domain.Store;
import study.seunghyun.ecommerce.domain.store.repository.StoreRepository;
import study.seunghyun.ecommerce.global.BusinessException;
import study.seunghyun.ecommerce.global.ErrorCode;

@Component
@RequiredArgsConstructor
public class StoreAccess {

    private final StoreRepository storeRepository;

    // 구매자 조회용: 삭제·탈퇴로 비활성된 상점은 없는 상점으로 취급
    public Store requireActiveStore(Long storeId) {
        return storeRepository.findById(storeId)
                .filter(Store::isActive)
                .orElseThrow(() -> new BusinessException(ErrorCode.STORE_NOT_FOUND));
    }

    public Store requireActiveOwnedStore(String loginId, Long storeId) {
        return requireOwner(loginId, requireActiveStore(storeId));
    }

    public Store requireOwnedStore(String loginId, Long storeId) {
        return requireOwner(loginId, storeRepository.findById(storeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.STORE_NOT_FOUND)));
    }

    private Store requireOwner(String loginId, Store store) {
        if (!store.isOwnedBy(loginId)) {
            throw new BusinessException(ErrorCode.NOT_STORE_OWNER);
        }
        if (!store.getMember().isActive()) {
            throw new BusinessException(ErrorCode.ALREADY_WITHDRAWN);
        }
        return store;
    }
}
