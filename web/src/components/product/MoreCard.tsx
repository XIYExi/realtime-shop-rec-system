import { Link } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';
import { cn } from '@/lib/utils';

interface MoreCardProps {
  title: string;
  description: string;
  linkTo: string;
  className?: string;
}

export function MoreCard({ title, description, linkTo, className }: MoreCardProps) {
  return (
    <Link
      to={linkTo}
      className={cn(
        // 移除渐变背景、圆角、阴影等AI风格，统一为极简风格
        'group block overflow-hidden transition-transform duration-300 will-change-transform',
        'hover:scale-[1.01] border border-gray-200 bg-white',
        'flex flex-col items-center justify-center p-6 text-center',
        className
      )}
    >
      {/* 移除阴影、圆角 */}
      <div className="w-16 h-16 bg-gray-50 flex items-center justify-center mb-4 transition-colors">
        <ChevronRight className="w-8 h-8 text-gray-400 group-hover:text-gray-600 transition-colors" />
      </div>
      <h3 className="text-lg font-semibold text-gray-900 mb-2">{title}</h3>
      <p className="text-sm text-gray-600">{description}</p>
    </Link>
  );
}