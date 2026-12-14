export function SiteFooter() {
  return (
    <footer className="flex flex-wrap justify-between gap-4 border-t border-line bg-surface px-4 py-7 text-[15px] text-muted md:px-16">
      <span>Digital Account Opening</span>
      <span className="flex gap-4">
        <a className="font-bold text-primary" href="#privacy">
          Privacy notice
        </a>
        <a className="font-bold text-primary" href="#access">
          Accessibility statement
        </a>
      </span>
    </footer>
  );
}
