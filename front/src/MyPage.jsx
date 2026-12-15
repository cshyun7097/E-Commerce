import { useState } from 'react'
import { api } from './api'
import { Feedback } from './Feedback'
import { SellerStores } from './SellerStores'

export function MyPage({ profile, onRefresh, onPasswordChanged }) {
  const [tab, setTab] = useState('profile')
  const [message, setMessage] = useState('')
  const member = profile.data

  return <section className="my-page" aria-labelledby="my-page-title">
    <div className="section-heading"><div><h2 id="my-page-title">마이페이지</h2>
      {member && <p>{member.name} · {member.role === 'SELLER' ? '판매자' : '구매자'}</p>}
    </div></div>
    <Feedback result={profile} onRetry={onRefresh} />
    {member && <>
      {member.role === 'SELLER' && <nav className="management-tabs" aria-label="마이페이지 메뉴">
        <button type="button" aria-current={tab === 'profile' ? 'page' : undefined} onClick={() => setTab('profile')}>회원정보</button>
        <button type="button" aria-current={tab === 'stores' ? 'page' : undefined} onClick={() => setTab('stores')}>내 가게</button>
      </nav>}
      {tab === 'stores' && member.role === 'SELLER' ? <SellerStores /> :
        <ProfileForm member={member} message={message} onSave={() => {
          setMessage('회원정보를 저장했습니다.')
          onRefresh()
        }} onPasswordChanged={onPasswordChanged} />}
    </>}
  </section>
}

function ProfileForm({ member, message, onSave, onPasswordChanged }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function submit(event) {
    event.preventDefault()
    const { currentPassword, phoneNumber, address, newPassword, confirmation } =
      Object.fromEntries(new FormData(event.currentTarget))
    if (newPassword !== confirmation) {
      setError('새 비밀번호와 확인 값이 일치하지 않습니다.')
      return
    }
    if (address.trim() === '') {
      setError('주소를 입력해 주세요.')
      return
    }

    setBusy(true)
    setError('')
    try {
      await api('/members/me', {
        method: 'PATCH',
        body: {
          currentPassword,
          ...(phoneNumber !== member.phoneNumber && { phoneNumber }),
          ...(address.trim() !== member.address && { address: address.trim() }),
          ...(newPassword && { newPassword }),
        },
      })
      if (newPassword) onPasswordChanged()
      else onSave()
    } catch (failure) {
      setError(failure.message)
    } finally {
      setBusy(false)
    }
  }

  return <form className="form management-card" onSubmit={submit}>
    <h3>회원정보 수정</h3>
    <p>아이디 {member.loginId}</p>
    <fieldset className="form" disabled={busy}>
      <label>주소<input name="address" defaultValue={member.address} required maxLength={255} autoComplete="street-address" /></label>
      <label>휴대전화<input name="phoneNumber" type="tel" defaultValue={member.phoneNumber} required pattern="01[0-9]-?[0-9]{3,4}-?[0-9]{4}" autoComplete="tel" /></label>
      <label>현재 비밀번호<input name="currentPassword" type="password" required autoComplete="current-password" /></label>
      <label>새 비밀번호 (선택)<input name="newPassword" type="password" minLength={8} maxLength={20} autoComplete="new-password" /></label>
      <label>새 비밀번호 확인<input name="confirmation" type="password" autoComplete="new-password" /></label>
      <button className="primary">{busy ? '저장 중…' : '회원정보 저장'}</button>
    </fieldset>
    {error ? <p role="alert" className="error">{error}</p> : message && <p role="status">{message}</p>}
  </form>
}
