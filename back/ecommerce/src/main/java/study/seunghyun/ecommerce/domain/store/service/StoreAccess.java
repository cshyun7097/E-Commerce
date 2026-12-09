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

    public Store requireActiveOwnedStore(String loginId, Long storeId) {
        Store store = storeRepository.findById(storeId)
                .filter(Store::isActive)
                .orElseThrow(() -> new BusinessException(ErrorCode.STORE_NOT_FOUND));
        if (!store.isOwnedBy(loginId)) {
            throw new BusinessException(ErrorCode.NOT_STORE_OWNER);
        }
        if (!store.getMember().isActive()) {
            throw new BusinessException(ErrorCode.ALREADY_WITHDRAWN);
        }
        return store;
    }
}
