package main

import (
	"bufio"
	"fmt"
	"os"
	"strconv"
	"strings"
)

func main() {
	scanner := bufio.NewScanner(os.Stdin)
	if scanner.Scan() { // 只读第一行
		parts := strings.Fields(scanner.Text())
		if len(parts) >= 2 {
			a, _ := strconv.Atoi(parts[0])
			b, _ := strconv.Atoi(parts[1])
			if a > b {
				fmt.Println(a)
			} else {
				fmt.Println(b)
			}
		}
	}
	// 不需要循环，读一行就结束
}
