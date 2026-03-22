import os
import re

def clean_colors(filepath):
    with open(filepath, 'r', encoding='utf-8') as f:
        content = f.read()

    new_content = content
    
    # Replace background colors
    new_content = re.sub(r'\bbg-(blue|red|purple|orange|green|yellow|indigo)-50\b', 'bg-gray-50', new_content)
    new_content = re.sub(r'\bbg-(blue|red|purple|orange|green|yellow|indigo)-500\b', 'bg-gray-900 text-white', new_content)
    new_content = re.sub(r'\bbg-(blue|red|purple|orange|green|yellow|indigo)-600\b', 'bg-black text-white', new_content)
    new_content = re.sub(r'\bbg-(blue|red|purple|orange|green|yellow|indigo)-50/50\b', 'bg-gray-50', new_content)
    
    # Replace border colors
    new_content = re.sub(r'\bborder-(blue|red|purple|orange|green|yellow|indigo)-100\b', 'border-gray-200', new_content)
    new_content = re.sub(r'\bborder-(blue|red|purple|orange|green|yellow|indigo)-500\b', 'border-gray-900', new_content)
    new_content = re.sub(r'\bborder-(blue|red|purple|orange|green|yellow|indigo)-600\b', 'border-black', new_content)
    
    # Replace text colors
    new_content = re.sub(r'\btext-(blue|red|purple|orange|green|yellow|indigo)-500\b', 'text-gray-900', new_content)
    new_content = re.sub(r'\btext-(blue|red|purple|orange|green|yellow|indigo)-600\b', 'text-black', new_content)

    # Specific fix for double text-white
    new_content = new_content.replace('text-white text-white', 'text-white')

    if new_content != content:
        with open(filepath, 'w', encoding='utf-8') as f:
            f.write(new_content)
        print(f"Updated colors: {filepath}")

def main():
    src_dir = r"c:\coding\aws-rec-boot\web\src"
    for root, dirs, files in os.walk(src_dir):
        for file in files:
            if file.endswith('.tsx') or file.endswith('.ts'):
                clean_colors(os.path.join(root, file))

if __name__ == "__main__":
    main()
