package study.seunghyun.ecommerce.domain.member.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import study.seunghyun.ecommerce.domain.member.domain.Member;

import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface MemberRepository extends JpaRepository<Member, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Member m where m.loginId = :loginId")
    Optional<Member> lockByLoginId(String loginId);

    boolean existsByLoginId(String loginId);

    Optional<Member> findByLoginId(String loginId);
}
