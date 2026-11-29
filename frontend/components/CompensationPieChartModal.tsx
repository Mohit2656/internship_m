"use client";

import { useEffect, useRef, useState } from "react";
import { ChartSlice } from "@/lib/compensation";
import { exportChartToPng, exportChartToPdf } from "@/lib/overview-export";

export interface OverviewPieChartModalProps {
  isOpen: boolean;
  onClose: () => void;
  title: string;
  metricLabel: string;
  metricValue: string | number;
  subtitle?: string;
  slices: ChartSlice[];
  sessionName?: string;
}

export function CompensationPieChartModal({
  isOpen,
  onClose,
  title,
  metricLabel,
  metricValue,
  subtitle,
  slices = [],
  sessionName,
}: OverviewPieChartModalProps) {
  const [hoveredSlice, setHoveredSlice] = useState<ChartSlice | null>(null);
  const [exporting, setExporting] = useState<"png" | "pdf" | null>(null);
  const svgRef = useRef<SVGSVGElement>(null);

  useEffect(() => {
    if (!isOpen) return;
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  // Filter out any 0 percentage slices for clean rendering
  const validSlices = slices.filter((s) => s.percentage > 0 || s.count > 0);
  const totalPercentage = validSlices.reduce((acc, s) => acc + s.percentage, 0);

  // SVG Geometry - 260px provides an ideal balance with comfortable breathing room
  const size = 260;
  const center = size / 2;
  const radius = size * 0.42; // ~109.2px
  const innerRadius = radius * 0.52; // ~56.8px cutout (diameter ~114px)

  let currentAngle = -Math.PI / 2; // start from top (12 o'clock)

  const piePaths = validSlices.map((slice) => {
    const fraction = totalPercentage > 0 ? slice.percentage / totalPercentage : 1 / validSlices.length;
    const angleDelta = fraction * 2 * Math.PI;
    const startAngle = currentAngle;
    const endAngle = currentAngle + angleDelta;
    currentAngle = endAngle;

    // Special case: full circle (single slice)
    if (fraction >= 0.999) {
      return {
        slice,
        isFullCircle: true,
      };
    }

    const x1 = center + radius * Math.cos(startAngle);
    const y1 = center + radius * Math.sin(startAngle);
    const x2 = center + radius * Math.cos(endAngle);
    const y2 = center + radius * Math.sin(endAngle);
    const largeArcFlag = angleDelta > Math.PI ? 1 : 0;

    const d = `M ${center} ${center} L ${x1} ${y1} A ${radius} ${radius} 0 ${largeArcFlag} 1 ${x2} ${y2} Z`;

    return {
      slice,
      d,
      isFullCircle: false,
    };
  });

  // Split label into lines if needed for optimal donut center readability
  const formatCenterLabel = (label: string): string[] => {
    const clean = String(label || "").trim();
    if (!clean) return [];
    if (clean.length <= 13) return [clean];
    const words = clean.split(/\s+/);
    if (words.length <= 1) return [clean.slice(0, 11) + "…"];
    const mid = Math.ceil(words.length / 2);
    const line1 = words.slice(0, mid).join(" ");
    const line2 = words.slice(mid).join(" ");
    return [line1, line2];
  };

  const centerLabelLines = formatCenterLabel(metricLabel);

  const handleDownload = async (format: "png" | "pdf") => {
    setExporting(format);
    try {
      const filename = `IMS_Chart_${title.replace(/[^a-zA-Z0-9]/g, "_")}_${new Date().toISOString().slice(0, 10)}`;
      const chartExportSlices = validSlices.map((s) => ({
        label: s.label,
        value: s.count,
        percentage: s.percentage,
        formattedValue: s.formattedValue || String(s.count),
        color: s.color,
      }));

      const opts = {
        filename,
        title: `${title} — Distribution Chart`,
        sessionName: sessionName || "Active Academic Session",
        subtitle,
        slices: chartExportSlices,
        svgElement: svgRef.current,
        totalLabel: metricLabel,
        totalFormatted: String(metricValue),
      };

      if (format === "png") {
        await exportChartToPng(opts);
      } else {
        exportChartToPdf(opts);
      }
    } finally {
      setExporting(null);
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="chart-modal-title"
      className="fixed inset-0 z-50 flex items-center justify-center p-4 sm:p-6 bg-slate-950/60 backdrop-blur-xs animate-in fade-in duration-200"
      onClick={onClose}
    >
      <div
        className="relative w-full max-w-2xl sm:max-w-3xl rounded-2xl border border-slate-200 bg-white p-6 sm:p-7 shadow-2xl dark:border-slate-800 dark:bg-slate-900 animate-in zoom-in-95 duration-150"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="flex items-start justify-between gap-4 border-b border-slate-100 pb-4 dark:border-slate-800">
          <div>
            <div className="flex items-center gap-2.5">
              <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-blue-50 text-blue-600 dark:bg-blue-950/60 dark:text-blue-400 shrink-0">
                <svg
                  className="h-4.5 w-4.5"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="2"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                >
                  <path d="M21.21 15.89A10 10 0 1 1 8 2.83" />
                  <path d="M22 12A10 10 0 0 0 12 2v10z" />
                </svg>
              </span>
              <h3 id="chart-modal-title" className="text-lg font-bold text-slate-900 dark:text-slate-100">
                {title} — Distribution
              </h3>
            </div>
            <p className="mt-1 text-xs text-slate-500 dark:text-slate-400">
              {subtitle || `Statistical breakdown and distribution for ${metricLabel.toLowerCase()}.`}
              {sessionName && ` • Academic Session: ${sessionName}`}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close dialog"
            className="modal-close-btn compact-btn rounded-xl p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-600 dark:hover:bg-slate-800 dark:hover:text-slate-200 transition-colors shrink-0"
          >
            <svg className="h-5 w-5" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <path strokeLinecap="round" strokeLinejoin="round" d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </div>

        {/* Content */}
        <div className="mt-6 flex flex-col md:flex-row items-center md:items-start gap-8">
          {/* Pie Chart SVG Area */}
          <div className="relative shrink-0 flex flex-col items-center justify-center">
            {validSlices.length === 0 ? (
              <div className="flex h-64 w-64 items-center justify-center rounded-full border border-dashed border-slate-300 dark:border-slate-700 text-xs text-slate-400 text-center p-4">
                No distribution data recorded for this metric in this academic session.
              </div>
            ) : (
              <div className="relative flex items-center justify-center">
                <svg
                  ref={svgRef}
                  width={size}
                  height={size}
                  viewBox={`0 0 ${size} ${size}`}
                  className="overflow-visible select-none drop-shadow-xs"
                >
                  {piePaths.map(({ slice, d, isFullCircle }) => {
                    const isHovered = hoveredSlice?.id === slice.id;
                    if (isFullCircle) {
                      return (
                        <circle
                          key={slice.id}
                          cx={center}
                          cy={center}
                          r={radius}
                          fill={slice.color}
                          stroke="#ffffff"
                          strokeWidth="2"
                          className="cursor-pointer transition-all duration-200"
                          onMouseEnter={() => setHoveredSlice(slice)}
                          onMouseLeave={() => setHoveredSlice(null)}
                        />
                      );
                    }
                    return (
                      <path
                        key={slice.id}
                        d={d}
                        fill={slice.color}
                        stroke="#ffffff"
                        strokeWidth="2"
                        className={`cursor-pointer transition-all duration-200 ${
                          isHovered ? "opacity-100 filter drop-shadow-md scale-[1.03]" : "opacity-90 hover:opacity-100"
                        }`}
                        style={{ transformOrigin: `${center}px ${center}px` }}
                        onMouseEnter={() => setHoveredSlice(slice)}
                        onMouseLeave={() => setHoveredSlice(null)}
                      />
                    );
                  })}
                  {/* Center badge cutout */}
                  <circle cx={center} cy={center} r={innerRadius} fill="white" className="dark:fill-slate-900" />
                  
                  {/* Center text elements with clean multi-line SVG rendering */}
                  {centerLabelLines.length === 1 ? (
                    <>
                      <text
                        x={center}
                        y={center - 7}
                        textAnchor="middle"
                        className="text-[11px] font-medium fill-slate-500 dark:fill-slate-400"
                      >
                        {centerLabelLines[0]}
                      </text>
                      <text
                        x={center}
                        y={center + 14}
                        textAnchor="middle"
                        className="text-sm font-bold fill-slate-900 dark:fill-slate-100"
                      >
                        {metricValue}
                      </text>
                    </>
                  ) : (
                    <>
                      <text
                        x={center}
                        y={center - 14}
                        textAnchor="middle"
                        className="text-[10px] font-medium fill-slate-500 dark:fill-slate-400"
                      >
                        {centerLabelLines[0]}
                      </text>
                      <text
                        x={center}
                        y={center - 1}
                        textAnchor="middle"
                        className="text-[10px] font-medium fill-slate-500 dark:fill-slate-400"
                      >
                        {centerLabelLines[1]}
                      </text>
                      <text
                        x={center}
                        y={center + 17}
                        textAnchor="middle"
                        className="text-sm font-bold fill-slate-900 dark:fill-slate-100"
                      >
                        {metricValue}
                      </text>
                    </>
                  )}
                </svg>

                {/* Interactive Tooltip Card */}
                {hoveredSlice && (
                  <div className="pointer-events-none absolute -bottom-3 left-1/2 -translate-x-1/2 w-max max-w-[260px] rounded-lg bg-slate-900 px-3 py-1.5 text-center text-xs text-white shadow-xl dark:bg-slate-800 border border-slate-700/60 z-20 animate-in fade-in zoom-in-95">
                    <p className="font-semibold">{hoveredSlice.label}</p>
                    <p className="text-[11px] text-slate-300">
                      {hoveredSlice.tooltipText || `${hoveredSlice.formattedValue} (${hoveredSlice.percentage}%)`}
                    </p>
                  </div>
                )}
              </div>
            )}
          </div>

          {/* Legends and Metrics */}
          <div className="w-full min-w-0 flex-1">
            <h4 className="text-xs font-bold uppercase tracking-wider text-slate-400 dark:text-slate-500 mb-2.5">
              Breakdown & Distribution
            </h4>
            <div className="space-y-2 max-h-64 overflow-y-auto pr-1">
              {validSlices.map((slice) => {
                const isHovered = hoveredSlice?.id === slice.id;
                return (
                  <div
                    key={slice.id}
                    onMouseEnter={() => setHoveredSlice(slice)}
                    onMouseLeave={() => setHoveredSlice(null)}
                    className={`flex items-center justify-between gap-3 p-2.5 rounded-xl border text-xs transition-colors cursor-pointer ${
                      isHovered
                        ? "border-blue-400 bg-blue-50/70 dark:border-blue-700 dark:bg-blue-950/40"
                        : "border-slate-100 bg-slate-50/50 hover:bg-slate-100/70 dark:border-slate-800 dark:bg-slate-850"
                    }`}
                  >
                    <div className="flex items-center gap-2.5 min-w-0 flex-1">
                      <span
                        className="h-3 w-3 shrink-0 rounded-full"
                        style={{ backgroundColor: slice.color }}
                      />
                      <span className="font-medium text-slate-800 dark:text-slate-200 text-xs">
                        {slice.label}
                      </span>
                    </div>
                    <div className="flex items-center gap-2 shrink-0 font-semibold text-right">
                      <span className="text-slate-900 dark:text-slate-100 text-xs">
                        {slice.formattedValue}
                      </span>
                      <span className="rounded-md bg-white dark:bg-slate-800 px-2 py-0.5 text-[10px] font-bold text-slate-600 dark:text-slate-300 border border-slate-200 dark:border-slate-700">
                        {slice.percentage}%
                      </span>
                    </div>
                  </div>
                );
              })}
            </div>

            {validSlices.length > 0 && (
              <p className="mt-3 text-[11px] text-slate-500 dark:text-slate-400 italic">
                Hover over slices or legend items to inspect interactive details.
              </p>
            )}
          </div>
        </div>

        {/* Footer with Chart Downloads & Close */}
        <div className="mt-6 flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-4 dark:border-slate-800">
          <div className="flex items-center gap-2">
            <span className="text-[11px] font-medium text-slate-500 dark:text-slate-400">Export Chart:</span>
            <button
              type="button"
              disabled={exporting !== null || validSlices.length === 0}
              onClick={() => handleDownload("png")}
              className="modal-export-btn compact-btn inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 shadow-xs hover:bg-slate-50 disabled:opacity-50 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200 dark:hover:bg-slate-750 transition-colors"
            >
              <svg className="h-3.5 w-3.5 text-blue-600" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M4 16l4.586-4.586a2 2 0 012.828 0L16 16m-2-2l1.586-1.586a2 2 0 012.828 0L20 14m-6-6h.01M6 20h12a2 2 0 002-2V6a2 2 0 00-2-2H6a2 2 0 00-2 2v12a2 2 0 002 2z" />
              </svg>
              {exporting === "png" ? "Saving…" : "PNG (.png)"}
            </button>
            <button
              type="button"
              disabled={exporting !== null || validSlices.length === 0}
              onClick={() => handleDownload("pdf")}
              className="modal-export-btn compact-btn inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 shadow-xs hover:bg-slate-50 disabled:opacity-50 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-200 dark:hover:bg-slate-750 transition-colors"
            >
              <svg className="h-3.5 w-3.5 text-red-600" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M7 21h10a2 2 0 002-2V9.414a1 1 0 00-.293-.707l-5.414-5.414A1 1 0 0012.586 3H7a2 2 0 00-2 2v14a2 2 0 002 2z" />
              </svg>
              {exporting === "pdf" ? "Preparing…" : "PDF (.pdf)"}
            </button>
          </div>

          <button
            type="button"
            onClick={onClose}
            className="modal-close-btn compact-btn rounded-xl border border-slate-200 bg-white px-4 py-1.5 text-xs font-semibold text-slate-700 hover:bg-slate-50 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300 dark:hover:bg-slate-750 transition-colors"
          >
            Close
          </button>
        </div>
      </div>
    </div>
  );
}

// Re-export as OverviewPieChartModal for clear naming across all dashboard sections
export const OverviewPieChartModal = CompensationPieChartModal;
