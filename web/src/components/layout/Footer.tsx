import { cn } from '@/lib/utils';

interface FooterProps {
  className?: string;
}

export function Footer({ className }: FooterProps) {
  return (
    <footer className={cn('bg-gray-50 border-t border-gray-200', className)}>
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12">
        <div className="grid grid-cols-1 md:grid-cols-4 gap-8">
          {/* Brand */}
          <div className="col-span-1 md:col-span-2">
            <h3 className="text-lg font-semibold text-gray-900 mb-4">
              Amazon Rec
            </h3>
            <p className="text-sm text-gray-600 max-w-md">
              基于先进的推荐算法，为您提供个性化的商品推荐体验。
              支持实时流推荐、内容推荐和热门推荐多种算法。
            </p>
          </div>

          {/* Links */}
          <div>
            <h4 className="text-sm font-semibold text-gray-900 mb-4">推荐算法</h4>
            <ul className="space-y-2">
              <li>
                <span className="text-sm text-gray-600">实时流推荐</span>
              </li>
              <li>
                <span className="text-sm text-gray-600">内容推荐</span>
              </li>
              <li>
                <span className="text-sm text-gray-600">热门推荐</span>
              </li>
            </ul>
          </div>

          {/* Contact */}
          <div>
            <h4 className="text-sm font-semibold text-gray-900 mb-4">关于</h4>
            <ul className="space-y-2">
              <li>
                <span className="text-sm text-gray-600">基于 Spring Boot + React 构建</span>
              </li>
              <li>
                <span className="text-sm text-gray-600">Spark 推荐算法引擎</span>
              </li>
            </ul>
          </div>
        </div>

        <div className="mt-8 pt-8 border-t border-gray-200">
          <p className="text-center text-sm text-gray-500">
            © {new Date().getFullYear()} Amazon Rec. All rights reserved.
          </p>
        </div>
      </div>
    </footer>
  );
}
