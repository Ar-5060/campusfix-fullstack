const base =
  'block w-full rounded-lg border-0 bg-white px-3 py-2 text-sm text-slate-900 shadow-sm ring-1 ring-inset ' +
  'placeholder:text-slate-400 focus:ring-2 focus:ring-inset focus:ring-brand-600 disabled:bg-slate-50'

function Wrapper({ label, error, hint, required, children, htmlFor }) {
  return (
    <div>
      {label && (
        <label htmlFor={htmlFor} className="mb-1.5 block text-sm font-medium text-slate-700">
          {label} {required && <span className="text-rose-500">*</span>}
        </label>
      )}
      {children}
      {error ? <p className="mt-1.5 text-xs text-rose-600">{error}</p> : hint && <p className="mt-1.5 text-xs text-slate-500">{hint}</p>}
    </div>
  )
}

export function Input({ label, error, hint, required, id, ...props }) {
  return (
    <Wrapper label={label} error={error} hint={hint} required={required} htmlFor={id}>
      <input id={id} className={`${base} ${error ? 'ring-rose-400' : 'ring-slate-300'}`} {...props} />
    </Wrapper>
  )
}

export function TextArea({ label, error, hint, required, id, ...props }) {
  return (
    <Wrapper label={label} error={error} hint={hint} required={required} htmlFor={id}>
      <textarea id={id} rows={5} className={`${base} ${error ? 'ring-rose-400' : 'ring-slate-300'}`} {...props} />
    </Wrapper>
  )
}

export function Select({ label, error, hint, required, id, children, ...props }) {
  return (
    <Wrapper label={label} error={error} hint={hint} required={required} htmlFor={id}>
      <select id={id} className={`${base} pr-8 ${error ? 'ring-rose-400' : 'ring-slate-300'}`} {...props}>
        {children}
      </select>
    </Wrapper>
  )
}
