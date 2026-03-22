import os
import re

def clean_tailwind_classes(filepath):
    with open(filepath, 'r', encoding='utf-8') as f:
        content = f.read()

    # Define regex patterns for AI style tailwind classes
    patterns_to_remove = [
        r'\brounded-(?:sm|md|lg|xl|2xl|3xl|full|[0-9a-z]+)\b',
        r'\brounded\b',
        r'\bshadow-(?:sm|md|lg|xl|2xl|inner|none|[0-9a-z]+)\b',
        r'\bshadow\b',
        r'\bbg-gradient-to-[a-z]+\b',
        r'\bfrom-[a-z]+-[0-9]+\b',
        r'\bvia-[a-z]+-[0-9]+\b',
        r'\bto-[a-z]+-[0-9]+\b',
        r'\bring-(?:[a-z]+-[0-9]+|offset-[a-z]+-[0-9]+)\b',
        r'\bring\b',
        r'\bdrop-shadow(?:-[a-z]+)?\b',
        # Emojis (basic range)
        r'[\U00010000-\U0010ffff]',
    ]

    new_content = content
    for pattern in patterns_to_remove:
        new_content = re.sub(pattern, '', new_content)

    # Clean up multiple spaces inside class names caused by removals
    new_content = re.sub(r'className="([^"]*)"', lambda m: 'className="' + ' '.join(m.group(1).split()) + '"', new_content)
    new_content = re.sub(r"className='([^']*)'", lambda m: "className='" + ' '.join(m.group(1).split()) + "'", new_content)
    # Also handle template literals className={`...`}
    # This is harder with regex, but we can do a general space cleanup inside class strings
    
    # Apple UI style specific tweaks:
    # Change any bg-blue-500/600 to bg-black or similar? The rule says "don't use colored backgrounds"
    # Wait, buttons might need to be black/white.
    new_content = re.sub(r'\bbg-blue-(?:500|600|700)\b', 'bg-black text-white', new_content)
    new_content = re.sub(r'\btext-blue-(?:500|600|700)\b', 'text-black', new_content)
    new_content = re.sub(r'\bhover:bg-blue-(?:600|700|800)\b', 'hover:bg-gray-800', new_content)
    new_content = re.sub(r'\bhover:text-blue-(?:500|600|700)\b', 'hover:text-gray-600', new_content)
    
    # Change gray backgrounds to white or lighter grays?
    # new_content = re.sub(r'\bbg-gray-50\b', 'bg-white', new_content)
    
    # "动效部分，不能影响渲染性能，不能出现卡顿"
    # Ensure transition uses transform and opacity
    # replace generic transition-all with transition-transform or transition-opacity if possible, but that's hard via regex.
    # Add will-change-transform where hover:scale is used
    new_content = re.sub(r'\bhover:scale-\[([^\]]+)\]\b', r'hover:scale-[\1] will-change-transform', new_content)
    new_content = re.sub(r'\bhover:scale-([0-9]+)\b', r'hover:scale-\1 will-change-transform', new_content)

    if new_content != content:
        with open(filepath, 'w', encoding='utf-8') as f:
            f.write(new_content)
        print(f"Updated: {filepath}")

def main():
    src_dir = r"c:\coding\aws-rec-boot\web\src"
    for root, dirs, files in os.walk(src_dir):
        for file in files:
            if file.endswith('.tsx') or file.endswith('.ts'):
                clean_tailwind_classes(os.path.join(root, file))

if __name__ == "__main__":
    main()
