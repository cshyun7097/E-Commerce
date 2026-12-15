import { useEffect, useState } from 'react'
import { api, hasSession, saveSession } from './api'
import './App.css'

const won = (price) => `${Number(price).toLocaleString('ko-KR')}원`
const date = (value) => new Date(value).toLocaleDateString('ko-KR')
const statuses = { READY: '배송 준비 중', SHIPPING: '배송 중', DELIVERED: '배송 완료', CANCELED: '주문 취소' }
const searchPageSize = 20
const maxSearchPages = 10000 / searchPageSize // Elasticsearch result window

function useApi(path, revision = 0, isPublic = false) {
  const [result, setResult] = useState(null)
  useEffect(() => {
    if (!path) return
    const controller = new AbortController()
    api(path, { public: isPublic, signal: controller.signal }).then((data) => {
      if (!controller.signal.aborted) setResult({ path, revision, data })
    }).catch((error) => {
      if (!controller.signal.aborted) setResult({ path, revision, error: error.message })
    })
    return () => controller.abort()
  }, [path, revision, isPublic])
  return result?.path === path && result?.revision === revision ? result : {}
}

function Feedback({ result, empty, onRetry }) {
  if (result.error) return <p className="notice" role="alert">{result.error} {onRetry && <button className="text-button" onClick={onRetry}>다시 시도</button>}</p>
  if (!result.data) return <p className="notice" role="status">불러오는 중…</p>
  return empty ? <p className="notice">{empty}</p> : null
}

function Pagination({ result, setPage }) {
  if (!result || result.totalPages <= 1) return null
  return <nav className="pagination" aria-label="페이지">
    <button disabled={!result.page} onClick={() => setPage(result.page - 1)}>이전</button>
    <span>{result.page + 1} / {result.totalPages}</span>
    <button disabled={!result.hasNext} onClick={() => setPage(result.page + 1)}>다음</button>
  </nav>
}

function Dialog({ title, close, children }) {
  const [element, setElement] = useState(null)
  useEffect(() => { element?.showModal() }, [element])
  return <dialog ref={setElement} onCancel={(event) => { event.preventDefault(); close() }} aria-labelledby="dialog-title">
    <div className="dialog-heading"><h2 id="dialog-title">{title}</h2><button className="icon-button" onClick={close} aria-label="닫기">×</button></div>
    {children}
  </dialog>
}

function Account({ close, onLogin }) {
  const [signup, setSignup] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  async function submit(event) {
    event.preventDefault()
    const { accountType, ...fields } = Object.fromEntries(new FormData(event.currentTarget))
    setBusy(true)
    setError('')
    try {
      if (signup) {
        await api(`/members/signup/${accountType}`, { public: true, method: 'POST', body: fields })
        setSignup(false)
      }
      const session = await api('/members/login', { public: true, method: 'POST', body: { loginId: fields.loginId, password: fields.password } })
      saveSession(session)
      onLogin()
    } catch (failure) {
      setError(failure.message)
    } finally {
      setBusy(false)
    }
  }
  return <Dialog title={signup ? '회원가입' : '로그인'} close={() => !busy && close()}>
    <form className="form" onSubmit={submit}>
      {signup && <>
        <label>가입 유형<select name="accountType" required defaultValue="">
          <option value="" disabled>구매자 또는 판매자를 선택해 주세요</option>
          <option value="buyer">구매자</option>
          <option value="seller">판매자</option>
        </select></label>
        <label>이름<input name="name" required maxLength={50} autoComplete="name" /></label>
        <label>휴대전화<input name="phoneNumber" type="tel" required pattern="01[0-9]-?[0-9]{3,4}-?[0-9]{4}" autoComplete="tel" /></label>
        <label>주소<input name="address" required maxLength={255} autoComplete="street-address" /></label>
      </>}
      <label>아이디<input name="loginId" required pattern={signup ? '[a-z0-9]{4,20}' : undefined} autoComplete="username" /></label>
      {signup && <small>아이디는 영문 소문자와 숫자 4~20자, 비밀번호는 8~20자로 입력해 주세요.</small>}
      <label>비밀번호<input name="password" type="password" required minLength={signup ? 8 : undefined} maxLength={signup ? 20 : undefined} autoComplete={signup ? 'new-password' : 'current-password'} /></label>
      {error && <p className="error" role="alert">{error}</p>}
      <button className="primary" disabled={busy}>{busy ? '처리 중…' : signup ? '가입하기' : '로그인'}</button>
      <button type="button" className="text-button" disabled={busy} onClick={() => { setSignup(!signup); setError('') }}>{signup ? '로그인으로 돌아가기' : '회원가입'}</button>
    </form>
  </Dialog>
}

function Catalog({ selectProduct }) {
  const [storeId, setStoreId] = useState('')
  const [storePage, setStorePage] = useState(0)
  const [page, setPage] = useState(0)
  const [revision, setRevision] = useState(0)
  const [searchInput, setSearchInput] = useState('')
  const [keyword, setKeyword] = useState('')
  const searching = Boolean(keyword)
  const retry = () => setRevision((current) => current + 1)
  const stores = useApi(searching ? null : `/stores?page=${storePage}&size=20`, revision, true)
  const selected = stores.data?.content.find((store) => String(store.id) === storeId) ?? stores.data?.content[0]
  const searchParams = new URLSearchParams({ keyword, page, size: searchPageSize })
  const productPath = searching ? `/search/products?${searchParams}` :
    selected ? `/products?storeId=${selected.id}&page=${page}&size=12` : null
  const products = useApi(productPath, revision, true)
  const productPage = products.data
  const pagination = searching && productPage?.totalPages > maxSearchPages ? {
    ...productPage,
    totalPages: maxSearchPages,
    hasNext: productPage.hasNext && productPage.page + 1 < maxSearchPages,
  } : productPage

  function submitSearch(event) {
    event.preventDefault()
    const nextKeyword = searchInput.trim()
    if (!nextKeyword) return
    setKeyword(nextKeyword)
    setPage(0)
    if (nextKeyword === keyword && page === 0) retry()
  }

  return <section className="collection" id="collection">
    <div className="section-heading"><div><span className="eyebrow">THE SHOP</span><h2>컬렉션</h2></div>
      {selected && <label className="store-select">상점<select value={selected.id} onChange={(event) => { setStoreId(event.target.value); setPage(0) }}>
        {stores.data.content.map((store) => <option key={store.id} value={store.id}>{store.name}</option>)}
      </select></label>}
    </div>
    <form className="catalog-search" role="search" onSubmit={submitSearch}>
      <label>상품 검색<input type="search" value={searchInput} onChange={(event) => setSearchInput(event.target.value)} placeholder="상품명 또는 상점명" maxLength={100} /></label>
      <button className="primary" disabled={!searchInput.trim()}>검색</button>
    </form>
    {searching ? <div className="search-summary">
      <h3>‘{keyword}’ 검색 결과{productPage && ` · ${productPage.totalElements.toLocaleString('ko-KR')}개`}</h3>
      <button className="text-button" onClick={() => { setSearchInput(''); setKeyword(''); setPage(0) }}>검색 초기화</button>
    </div> : <Feedback result={stores} empty={stores.data?.content.length === 0 && '운영 중인 상점이 없습니다.'} onRetry={retry} />}
    {(searching || selected) && <>
      <Feedback result={products} empty={productPage?.content.length === 0 && (searching ? '검색 결과가 없습니다.' : '이 상점에 등록된 판매 상품이 없습니다.')} onRetry={retry} />
      <div className="product-grid">{productPage?.content.map((product) => <button className="product" key={product.id} onClick={() => selectProduct(product.id)}>
        <div className="product-art"><span>MOIRÉ</span><small>{searching ? product.storeName : product.code}</small></div>
        <div className="product-caption"><strong>{product.name}</strong><span>{won(product.price)}</span></div>
      </button>)}</div>
      <Pagination result={pagination} setPage={setPage} />
    </>}
    <Pagination result={stores.data} setPage={(next) => { setStoreId(''); setPage(0); setStorePage(next) }} />
  </section>
}

function Product({ id, close, signedIn, signIn, canBuy, add }) {
  const [detailId, setDetailId] = useState('')
  const [reviewPage, setReviewPage] = useState(0)
  const [error, setError] = useState('')
  const product = useApi(`/products/${id}`, 0, true)
  const details = useApi(`/products/${id}/details`, 0, true)
  const reviews = useApi(`/products/${id}/reviews?page=${reviewPage}&size=5`, 0, true)
  const selected = details.data?.find((detail) => String(detail.id) === detailId)
  return <Dialog title={product.data?.name ?? '상품 상세'} close={close}>
    <Feedback result={product} />
    {product.data && <><p className="detail-description">{product.data.description}</p><p className="price">{won(selected?.price ?? product.data.price)}</p></>}
    <Feedback result={details} empty={details.data?.length === 0 && '선택 가능한 사이즈가 없습니다.'} />
    {details.data?.length > 0 && <label>사이즈<select value={detailId} onChange={(event) => setDetailId(event.target.value)}>
      <option value="">사이즈 선택</option>
      {details.data.map((detail) => <option key={detail.id} value={detail.id} disabled={detail.stock < 1}>{detail.size} · {won(detail.price)}{detail.stock < 1 ? ' · 품절' : ` · 재고 ${detail.stock}개`}</option>)}
    </select></label>}
    {error && <p className="error" role="alert">{error}</p>}
    <button className="primary full" disabled={!selected || !product.data || !canBuy} onClick={() => {
      const failure = add(product.data, selected)
      if (failure) setError(failure)
      else close()
    }}>장바구니에 담기</button>
    {!signedIn ? <button className="text-button" onClick={signIn}>로그인하고 주문하기</button> :
      !canBuy && <small>구매자 계정으로 주문할 수 있습니다.</small>}
    <div className="reviews"><h3>상품 후기</h3>
      <Feedback result={reviews} empty={reviews.data?.content.length === 0 && '아직 등록된 후기가 없습니다.'} />
      {reviews.data?.content.map((review) => <article key={review.id}><small>{review.memberName} · {date(review.createdAt)}</small><p>{review.content}</p></article>)}
      <Pagination result={reviews.data} setPage={setReviewPage} />
    </div>
  </Dialog>
}

function Cart({ items, setItems, member, close, ordered }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setError('')
    const body = { ...Object.fromEntries(new FormData(event.currentTarget)), items: items.map(({ detailId, quantity }) => ({ detailId, quantity })) }
    try {
      const order = await api('/orders', { method: 'POST', body })
      ordered(order)
    } catch (failure) {
      setError(failure.message)
    } finally {
      setBusy(false)
    }
  }
  return <Dialog title="장바구니" close={() => !busy && close()}>
    {items.length === 0 ? <p className="notice">장바구니가 비어 있습니다.</p> : <>
      {items.map((item) => <div className="cart-row" key={item.detailId}>
        <div><strong>{item.name}</strong><small>{item.size} · {won(item.price)}</small></div>
        <label>수량<select disabled={busy} value={item.quantity} onChange={(event) => setItems(items.map((line) => line === item ? { ...line, quantity: Number(event.target.value) } : line))}>
          {Array.from({ length: Math.min(item.stock, 1000) }, (_, index) => <option key={index + 1}>{index + 1}</option>)}
        </select></label>
        <button type="button" className="text-button" disabled={busy} onClick={() => setItems(items.filter((line) => line !== item))}>삭제</button>
      </div>)}
      <p className="total">예상 합계 <strong>{won(items.reduce((sum, item) => sum + item.price * item.quantity, 0))}</strong></p>
      <form className="form" onSubmit={submit}>
        <label>받는 분<input name="receiverName" defaultValue={member.name} maxLength={50} required /></label>
        <label>휴대전화<input name="receiverPhone" defaultValue={member.phoneNumber} type="tel" pattern="01[0-9]-?[0-9]{3,4}-?[0-9]{4}" required /></label>
        <label>배송지<input name="address" defaultValue={member.address} maxLength={255} autoComplete="street-address" /></label>
        {error && <p className="error" role="alert">{error}</p>}
        <button className="primary" disabled={busy}>{busy ? '주문 접수 중…' : '주문하기'}</button>
      </form>
    </>}
  </Dialog>
}

function Orders({ close }) {
  const [page, setPage] = useState(0)
  const [revision, setRevision] = useState(0)
  const [pending, setPending] = useState(false)
  const [message, setMessage] = useState('')
  const [review, setReview] = useState(null)
  const orders = useApi(`/orders?page=${page}&size=10`, revision)
  async function mutate(path, body, success) {
    setPending(true)
    setMessage('')
    try {
      await api(path, { method: 'POST', body })
      setMessage(success)
      setReview(null)
      setRevision(revision + 1)
    } catch (failure) {
      setMessage(failure.message)
    } finally {
      setPending(false)
    }
  }
  return <Dialog title="주문 내역" close={() => !pending && close()}>
    <Feedback result={orders} empty={orders.data?.content.length === 0 && '주문 내역이 없습니다.'} onRetry={() => setRevision(revision + 1)} />
    {message && <p className="notice" role="status">{message}</p>}
    {orders.data?.content.map((order) => <article className="order" key={order.id}>
      <div className="total"><strong>주문 #{order.id}</strong><span>{statuses[order.status === 'CANCELED' ? order.status : order.deliveryStatus] ?? '주문 접수'}</span></div>
      <small>{date(order.createdAt)} · {won(order.totalPrice)}</small>
      <ul>{order.items.map((item, index) => <li key={index}>{item.productName} / {item.size} × {item.quantity}</li>)}</ul>
      {order.deliveryStatus === 'READY' && order.status === 'ORDERED' && <button className="text-button" disabled={pending} onClick={() => {
        if (window.confirm('이 주문을 취소할까요?')) mutate(`/orders/${order.id}/cancel`, undefined, '주문이 취소되었습니다.')
      }}>주문 취소</button>}
      {order.deliveryStatus === 'DELIVERED' && [...new Map(order.items.map((item) => [item.productId, item])).values()].map((item) => <button className="text-button" disabled={pending} key={item.productId} onClick={() => setReview({ orderId: order.id, productId: item.productId, name: item.productName })}>{item.productName} 후기 작성</button>)}
    </article>)}
    {review && <form className="form" key={`${review.orderId}/${review.productId}`} onSubmit={(event) => {
      event.preventDefault()
      const content = new FormData(event.currentTarget).get('content').trim()
      if (content) mutate('/reviews', { orderId: review.orderId, productId: review.productId, content }, '후기를 등록했습니다.')
      else setMessage('후기 내용을 입력해 주세요.')
    }}>
      <label>{review.name} 후기<textarea name="content" required maxLength={1000} rows={4} /></label>
      <button className="primary" disabled={pending}>후기 등록</button>
    </form>}
    <Pagination result={orders.data} setPage={setPage} />
  </Dialog>
}

export default function App() {
  const [signedIn, setSignedIn] = useState(hasSession)
  const [revision, setRevision] = useState(0)
  const [panel, setPanel] = useState(null)
  const [cart, setCart] = useState([])
  const [message, setMessage] = useState('')
  const profile = useApi(signedIn ? '/members/me' : null, revision)
  const member = profile.data
  const canBuy = member?.role === 'BUYER'
  const close = () => setPanel(null)

  useEffect(() => {
    function expire() {
      setSignedIn(false)
      setCart([])
      setPanel('account')
      setMessage('로그인 시간이 만료되었습니다. 다시 로그인해 주세요.')
    }
    window.addEventListener('session-expired', expire)
    return () => window.removeEventListener('session-expired', expire)
  }, [])

  async function logout() {
    try {
      await api('/members/logout', { method: 'POST' })
      saveSession(null)
      setSignedIn(false)
      setCart([])
      close()
      setMessage('')
    } catch (error) {
      setMessage(error.message)
    }
  }

  function add(product, detail) {
    if (cart.length && cart[0].storeId !== product.storeId) return '상점별로 주문할 수 있습니다. 기존 장바구니를 먼저 주문하거나 비워 주세요.'
    const existing = cart.find((item) => item.detailId === detail.id)
    const quantity = (existing?.quantity ?? 0) + 1
    if (quantity > Math.min(detail.stock, 1000)) return '선택 가능한 수량을 초과했습니다.'
    if (!existing && cart.length >= 50) return '한 주문에 최대 50개 옵션을 담을 수 있습니다.'
    const line = { detailId: detail.id, storeId: product.storeId, name: product.name, size: detail.size, price: detail.price, stock: detail.stock, quantity }
    setCart(existing ? cart.map((item) => item === existing ? line : item) : [...cart, line])
    setMessage(`${product.name}을(를) 장바구니에 담았습니다.`)
    return ''
  }

  return <>
    <header className="header"><div className="header-inner">
      <a className="wordmark" href="#">MOIRÉ<span>.</span></a>
      <nav aria-label="주 메뉴"><a href="#collection">컬렉션</a>
        {canBuy && <button onClick={() => setPanel('orders')}>주문 내역</button>}
      </nav>
      <div className="account-actions">
        {signedIn ? <button onClick={logout}>로그아웃</button> : <button onClick={() => setPanel('account')}>로그인</button>}
        <button onClick={() => setPanel(signedIn ? 'cart' : 'account')} disabled={signedIn && !canBuy}>장바구니 <span className="count">{cart.reduce((sum, item) => sum + item.quantity, 0)}</span></button>
      </div>
    </div></header>
    <main>
      <section className="hero">
        <div className="hero-copy"><span className="eyebrow"><i /> MOIRÉ STUDIO</span><h1>Everyday<br /><em>Layers.</em></h1><p>매일의 옷장에 자연스럽게 포개지는 옷.</p><a className="primary hero-link" href="#collection">컬렉션 둘러보기 <span aria-hidden="true">↗</span></a></div>
        <div className="hero-image" role="img" aria-label="차분한 색감의 재킷과 코트를 입은 두 모델" />
      </section>
      {message && <p className="notice announcement" role="status">{message}<button className="icon-button" aria-label="알림 닫기" onClick={() => setMessage('')}>×</button></p>}
      {profile.error && <Feedback result={profile} onRetry={() => setRevision(revision + 1)} />}
      <Catalog selectProduct={setPanel} />
    </main>
    <footer><a className="wordmark" href="#">MOIRÉ<span>.</span></a><a href="#collection">컬렉션</a></footer>
    {panel === 'account' && <Account close={close} onLogin={() => { setRevision(revision + 1); setSignedIn(true); setMessage(''); close() }} />}
    {typeof panel === 'number' && <Product key={panel} id={panel} close={close} signedIn={signedIn} signIn={() => setPanel('account')} canBuy={canBuy} add={add} />}
    {panel === 'cart' && canBuy && <Cart items={cart} setItems={setCart} member={member} close={close} ordered={(order) => {
      setCart([])
      setMessage(`주문 #${order.id}이 접수되었습니다.`)
      setPanel('orders')
    }} />}
    {panel === 'orders' && canBuy && <Orders close={close} />}
  </>
}
