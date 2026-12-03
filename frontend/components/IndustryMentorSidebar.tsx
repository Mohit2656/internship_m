"use client";

import Link from "next/link";

type Item = { href: string; label: string; exact?: boolean; nested?: string };

const groups: Array<{ heading: string; items: Item[] }> = [
  {
    heading: "Workspace",
    items: [
      { href: "/industry-mentor/dashboard", label: "Overview", exact: true },
      {
        href: "/industry-mentor/assigned-students",
        label: "Assigned Students",
        nested: "/industry-mentor/students",
      },
      { href: "/industry-mentor/feedback", label: "Feedback" },
      { href: "/industry-mentor/direct-messages", label: "Direct Messages" },
    ],
  },
  {
    heading: "Account",
    items: [{ href: "/industry-mentor/change-password", label: "Change Password" }],
  },
];

function isActive(item: Item, pathname: string) {
  const route = item.href.split("#")[0];
  if (item.nested && (pathname === item.nested || pathname.startsWith(`${item.nested}/`))) {
    return true;
  }
  return item.exact ? pathname === route : pathname === route || pathname.startsWith(`${route}/`);
}

export function IndustryMentorSidebar({
  pathname,
  open,
  onNavigate,
  onSignOut,
}: {
  pathname: string;
  open: boolean;
  onNavigate: () => void;
  onSignOut: () => void;
}) {
  return (
    <>
      <button
        type="button"
        aria-label="Close navigation"
        tabIndex={open ? 0 : -1}
        className="student-sidebar-backdrop"
        data-open={open}
        onClick={onNavigate}
      />
      <aside
        id="industry-mentor-navigation"
        className="student-sidebar"
        data-open={open}
        aria-label="Industry Mentor navigation"
      >
        <div className="student-sidebar-scroll">
          <div className="student-sidebar-header">
            <p className="student-sidebar-title">Industry Mentor</p>
            <button
              type="button"
              data-button-variant="text"
              className="student-sidebar-close"
              aria-label="Close navigation"
              onClick={onNavigate}
            >
              ×
            </button>
          </div>
          <nav aria-label="Industry Mentor sections" className="student-sidebar-nav">
            {groups.map((group) => (
              <section key={group.heading} className="student-sidebar-group" aria-label={group.heading}>
                <h2 className="student-sidebar-heading">{group.heading}</h2>
                {group.items.map((item) => (
                  <Link
                    key={item.href}
                    href={item.href}
                    className="student-sidebar-link"
                    aria-current={isActive(item, pathname) ? "page" : undefined}
                    onClick={onNavigate}
                  >
                    {item.label}
                  </Link>
                ))}
              </section>
            ))}
          </nav>
          <button
            type="button"
            data-button-variant="outline"
            onClick={onSignOut}
            className="student-sidebar-signout"
          >
            Logout
          </button>
        </div>
      </aside>
    </>
  );
}
