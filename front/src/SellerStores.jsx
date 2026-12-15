import { useState } from 'react'
import { api } from './api'
import { Feedback, Pagination } from './Feedback'
import { useApi } from './useApi'

const won = (price) => `${Number(price).toLocaleString('ko-KR')}원`

function useMutation() {
  const [revision, setRevision] = useState(0)
  const [busy, setBusy] = useState(false)
  const [feedback, setFeedback] = useState({})
  const reload = () => setRevision((value) => value + 1)

  async function send(path, options, message, onSuccess) {
    setBusy(true)
    setFeedback({})
    try {
      const data = await api(path, options)
      onSuccess?.(data)
      reload()
      setFeedback({ message })
    } catch (error) {
      setFeedback({ error: error.message })
    } finally {
      setBusy(false)
    }
  }

  return { revision, reload, busy, feedback, send }
}

function SaveFeedback({ feedback }) {
  if (feedback.error) return <p className="error" role="alert">{feedback.error}</p>
  if (feedback.message) return <p role="status">{feedback.message}</p>
  return null
}

export function SellerStores() {
  const [store, setStore] = useState(null)
  const [page, setPage] = useState(0)
  const mutation = useMutation()
  const stores = useApi(`/stores/mine?page=${page}&size=20`, mutation.revision)

  if (store) return <StoreProducts key={store.id} store={store} back={() => setStore(null)} />

  return <div className="management-stack">
    <form className="form management-card" onSubmit={(event) => {
      event.preventDefault()
      const form = event.currentTarget
      const name = new FormData(form).get('name').trim()
      if (!name) return
      mutation.send('/stores', { method: 'POST', body: { name } }, '가게를 등록했습니다.', () => {
        form.reset()
        setPage(0)
      })
    }}>
      <h3>가게 등록</h3>
      <label>가게 이름<input name="name" required maxLength={50} pattern=".*\S.*" disabled={mutation.busy} /></label>
      <button className="primary" disabled={mutation.busy}>가게 등록</button>
    </form>
    <section>
      <h3>내 가게 목록</h3>
      <SaveFeedback feedback={mutation.feedback} />
      <Feedback result={stores} empty={stores.data?.content.length === 0 && '등록된 가게가 없습니다.'} onRetry={mutation.reload} />
      {stores.data?.content.map((item) => <div className="management-row" key={item.id}>
        <strong>{item.name}</strong>
        <div className="management-actions">
          <button className="text-button" disabled={mutation.busy} onClick={() => setStore(item)}>상품 관리</button>
          <button className="text-button danger" disabled={mutation.busy} onClick={() => {
            if (!window.confirm(`‘${item.name}’ 가게를 삭제할까요?`)) return
            mutation.send(`/stores/${item.id}`, { method: 'DELETE' }, '가게를 삭제했습니다.', () => {
              if (page > 0 && stores.data.content.length === 1) setPage(page - 1)
            })
          }}>가게 삭제</button>
        </div>
      </div>)}
      <Pagination result={stores.data} setPage={setPage} />
    </section>
  </div>
}

function StoreProducts({ store, back }) {
  const [page, setPage] = useState(0)
  const [editor, setEditor] = useState(null)
  const mutation = useMutation()
  const path = `/stores/${store.id}/products`
  const products = useApi(`${path}?page=${page}&size=20`, mutation.revision)
  const productPath = editor?.product ? `${path}/${editor.product.id}` : null
  const product = useApi(productPath, mutation.revision)

  return <div className="management-stack">
    <button className="text-button management-back" disabled={mutation.busy} onClick={back}>← 내 가게 목록</button>
    <h3>{store.name} 상품 관리</h3>
    <SaveFeedback feedback={mutation.feedback} />
    {editor ? <>
      <button className="text-button management-back" disabled={mutation.busy} onClick={() => setEditor(null)}>← 상품 목록</button>
      {productPath && <Feedback result={product} onRetry={mutation.reload} />}
      {(!productPath || product.data) && <ProductForm key={product.data?.version ?? 'new'} product={product.data} busy={mutation.busy} save={(body) => {
        mutation.send(productPath ?? path, { method: productPath ? 'PUT' : 'POST', body },
          productPath ? '상품 정보를 저장했습니다.' : '상품을 등록했습니다.', (saved) => {
            if (!productPath) {
              setPage(0)
              setEditor({ product: saved })
            }
          })
      }} />}
      {productPath && product.data && <ProductOptions key={productPath} path={`${productPath}/details`} />}
    </> : <>
      <button className="primary management-back" onClick={() => setEditor({})}>상품 등록</button>
      <Feedback result={products} empty={products.data?.content.length === 0 && '등록된 상품이 없습니다.'} onRetry={mutation.reload} />
      {products.data?.content.map((item) => <div className="management-row" key={item.id}>
        <div><strong>{item.name}</strong><p>{item.code} · {won(item.price)}</p></div>
        <div className="management-actions">
          <button className="text-button" disabled={mutation.busy} onClick={() => setEditor({ product: item })}>수정 및 옵션 관리</button>
          <button className="text-button danger" disabled={mutation.busy} onClick={() => {
            if (!window.confirm(`‘${item.name}’ 상품을 삭제할까요?`)) return
            mutation.send(`${path}/${item.id}`, { method: 'DELETE' }, '상품을 삭제했습니다.', () => {
              if (page > 0 && products.data.content.length === 1) setPage(page - 1)
            })
          }}>상품 삭제</button>
        </div>
      </div>)}
      <Pagination result={products.data} setPage={setPage} />
    </>}
  </div>
}

function ProductForm({ product, busy, save }) {
  return <form className="form management-card" onSubmit={(event) => {
    event.preventDefault()
    const { name, code, description, price } = Object.fromEntries(new FormData(event.currentTarget))
    save({ name: name.trim(), code: code.trim(), description, price: Number(price),
      ...(product && { version: product.version }) })
  }}>
    <h3>{product ? '상품 정보 수정' : '새 상품 등록'}</h3>
    <fieldset className="form" disabled={busy}>
      <label>상품명<input name="name" required maxLength={100} pattern=".*\S.*" defaultValue={product?.name} /></label>
      <label>상품 코드<input name="code" required maxLength={50} pattern=".*\S.*" defaultValue={product?.code} /></label>
      <label>기본 가격 (원)<input name="price" type="number" required min={0} max={1000000000} defaultValue={product?.price} /></label>
      <label>상품 설명<textarea name="description" rows={4} maxLength={2000} defaultValue={product?.description ?? ''} /></label>
      <button className="primary">{product ? '상품 정보 저장' : '상품 등록'}</button>
    </fieldset>
  </form>
}

function ProductOptions({ path }) {
  const [editing, setEditing] = useState(null)
  const mutation = useMutation()
  const options = useApi(path, mutation.revision)
  const option = options.data?.find((item) => item.id === editing)

  return <section className="management-stack">
    <h3>사이즈·재고·가격 관리</h3>
    <SaveFeedback feedback={mutation.feedback} />
    <Feedback result={options} empty={options.data?.length === 0 && '등록된 옵션이 없습니다.'} onRetry={mutation.reload} />
    {options.data?.map((item) => <div className="management-row" key={item.id}>
      <div><strong>{item.size}</strong><p>재고 {item.stock}개 · {won(item.price)}</p></div>
      <div className="management-actions">
        <button className="text-button" disabled={mutation.busy} onClick={() => setEditing(item.id)}>옵션 수정</button>
        <button className="text-button danger" disabled={mutation.busy} onClick={() => {
          if (!window.confirm(`‘${item.size}’ 옵션을 삭제할까요?`)) return
          mutation.send(`${path}/${item.id}`, { method: 'DELETE' }, '옵션을 삭제했습니다.', () => {
            if (editing === item.id) setEditing(null)
          })
        }}>옵션 삭제</button>
      </div>
    </div>)}
    {options.data && <form key={`${option?.id ?? 'new'}-${mutation.revision}`} className="form management-card" onSubmit={(event) => {
      event.preventDefault()
      const { size, stock, price } = Object.fromEntries(new FormData(event.currentTarget))
      const body = { size: size.trim(), stock: Number(stock), price: Number(price), ...(option && { version: option.version }) }
      mutation.send(option ? `${path}/${option.id}` : path, { method: option ? 'PUT' : 'POST', body },
        option ? '옵션을 저장했습니다.' : '옵션을 등록했습니다.', () => setEditing(null))
    }}>
      <h3>{option ? '옵션 수정' : '옵션 등록'}</h3>
      <fieldset className="form" disabled={mutation.busy}>
        <label>사이즈<input name="size" required maxLength={20} pattern=".*\S.*" defaultValue={option?.size} /></label>
        <label>재고 (개)<input name="stock" type="number" required min={0} max={1000000} defaultValue={option?.stock} /></label>
        <label>옵션 가격 (원)<input name="price" type="number" required min={0} max={100000000} defaultValue={option?.price} /></label>
        <button className="primary">{option ? '옵션 저장' : '옵션 등록'}</button>
        {option && <button type="button" className="text-button" onClick={() => setEditing(null)}>수정 취소</button>}
      </fieldset>
    </form>}
  </section>
}
